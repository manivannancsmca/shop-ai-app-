package com.shop.order.application;

import com.shop.order.domain.BusinessRuleException;
import com.shop.order.domain.Coupon;
import com.shop.order.domain.DeliveryAddress;
import com.shop.order.domain.DeliverySlot;
import com.shop.order.domain.Order;
import com.shop.order.domain.OrderItem;
import com.shop.order.domain.Quote;
import com.shop.order.domain.ShopTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Checks price and stock, and saves the offer. It does not place an order. */
@Service
public class QuoteService {

    private final ProductClient productClient;
    private final StockClient stockClient;
    private final QuoteRepository quoteRepository;
    private final OrderRepository orderRepository;
    private final CouponService couponService;
    private final DeliveryService deliveryService;
    private final Duration quoteValidFor;

    public QuoteService(ProductClient productClient, StockClient stockClient, QuoteRepository quoteRepository,
                        OrderRepository orderRepository, CouponService couponService, DeliveryService deliveryService,
                        @Value("${order.quote-valid-for}") Duration quoteValidFor) {
        this.productClient = productClient;
        this.stockClient = stockClient;
        this.quoteRepository = quoteRepository;
        this.orderRepository = orderRepository;
        this.couponService = couponService;
        this.deliveryService = deliveryService;
        this.quoteValidFor = quoteValidFor;
    }

    /** delivery is null for the normal delivery with a courier. couponCode can be null too. */
    // No @Transactional here: we must not keep a database connection busy while we wait for other services
    public Quote createQuote(String customerId, List<RequestedItem> requestedItems, DeliveryAddress address,
                             ChosenDelivery delivery, String couponCode) {
        List<Long> productIds = requestedItems.stream().map(RequestedItem::productId).toList();
        if (productIds.stream().distinct().count() < productIds.size()) {
            throw new BusinessRuleException("DUPLICATE_PRODUCT", "Send each product once, with its quantity.");
        }

        DeliveryAddress deliveryAddress = address != null ? address : findLastAddress(customerId);
        DeliverySlot slot = delivery == null ? null : deliveryService.check(
                delivery.windowId(), delivery.day(), deliveryAddress.pinCode(), ShopTime.now());

        Coupon coupon = couponCode == null || couponCode.isBlank() ? null : couponService.find(couponCode);

        Map<Long, ProductInfo> products = new HashMap<>();
        for (ProductInfo product : productClient.getProducts(productIds)) {
            products.put(product.id(), product);
        }
        Map<Long, Integer> available = new HashMap<>();
        for (StockInfo stock : stockClient.getStock(productIds)) {
            available.put(stock.productId(), stock.available());
        }

        List<OrderItem> items = new ArrayList<>();
        for (RequestedItem requested : requestedItems) {
            ProductInfo product = products.get(requested.productId());
            if (product == null) {
                throw new BusinessRuleException("PRODUCT_NOT_AVAILABLE",
                        "Product " + requested.productId() + " cannot be bought now.");
            }
            if (available.getOrDefault(product.id(), 0) < requested.quantity()) {
                throw new BusinessRuleException("NOT_ENOUGH_STOCK", "Not enough stock for " + product.name() + ".");
            }
            items.add(createItem(product, requested.quantity(), coupon));
        }

        String currency = products.get(productIds.get(0)).currency(); // the shop has one currency
        if (coupon != null) {
            couponService.check(coupon, customerId, items);
        }

        Quote quote = new Quote(customerId, items, deliveryAddress, slot, currency,
                Instant.now().plus(quoteValidFor), coupon);
        return quoteRepository.save(quote);
    }

    /**
     * Shows the customer in the cart what a coupon does. Nothing is saved, and createQuote checks everything again.
     * Products that cannot be bought now are left out.
     */
    public CouponPreview previewCoupon(String customerId, List<RequestedItem> requestedItems, String couponCode) {
        Coupon coupon = couponService.find(couponCode);
        Map<Long, Integer> quantities = new HashMap<>();
        for (RequestedItem requested : requestedItems) {
            quantities.put(requested.productId(), requested.quantity());
        }

        List<OrderItem> items = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (ProductInfo product : productClient.getProducts(List.copyOf(quantities.keySet()))) {
            OrderItem item = createItem(product, quantities.get(product.id()), coupon);
            items.add(item);
            total = total.add(item.lineTotal());
        }

        couponService.check(coupon, customerId, items);
        BigDecimal discount = coupon.calculateDiscount(OrderItem.couponTotal(items));
        return new CouponPreview(coupon.getCode(), coupon.getCategory(), coupon.getPercent(), coupon.getAmount(),
                discount, total.subtract(discount));
    }

    /** The coupon can be null. */
    private OrderItem createItem(ProductInfo product, int quantity, Coupon coupon) {
        boolean couponApplies = coupon != null && coupon.isFor(product.category());
        return new OrderItem(product.id(), product.sku(), product.name(), product.price(), quantity, couponApplies);
    }

    @Transactional(readOnly = true)
    public Quote getQuote(String customerId, String quoteId) {
        Quote quote = quoteRepository.findByIdAndCustomerId(quoteId, customerId)
                .orElseThrow(() -> new NotFoundException("Quote " + quoteId + " was not found."));
        quote.getItems().size(); // JPA loads lists only when we use them
        return quote;
    }

    private DeliveryAddress findLastAddress(String customerId) {
        return orderRepository.findFirstByCustomerIdOrderByIdDesc(customerId)
                .map(Order::getAddress)
                .orElseThrow(() -> new BusinessRuleException("ADDRESS_MISSING",
                        "We do not know your address yet. Please use the cart for your first order."));
    }
}
