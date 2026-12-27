package com.shop.order.application;

import com.shop.order.domain.BusinessRuleException;
import com.shop.order.domain.Coupon;
import com.shop.order.domain.OrderItem;
import com.shop.order.domain.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/** Checks coupons for customers, and creates and stops them for admins. */
@Service
public class CouponService {

    /** After a cancelled order, the coupon can be used again. */
    private static final List<OrderStatus> CANCELLED =
            List.of(OrderStatus.CANCELLED, OrderStatus.REFUND_PENDING, OrderStatus.REFUNDED);

    private final CouponRepository couponRepository;
    private final OrderRepository orderRepository;
    private final ProductClient productClient;

    public CouponService(CouponRepository couponRepository, OrderRepository orderRepository, ProductClient productClient) {
        this.couponRepository = couponRepository;
        this.orderRepository = orderRepository;
        this.productClient = productClient;
    }

    @Transactional(readOnly = true)
    public Coupon find(String code) {
        String upperCode = code.strip().toUpperCase(Locale.ROOT); // customers also write "save10"
        return couponRepository.findByCode(upperCode).orElseThrow(() -> notValid(upperCode));
    }

    /** Throws an exception with a clear text if this customer cannot use the coupon for these products. */
    @Transactional(readOnly = true)
    public void check(Coupon coupon, String customerId, List<OrderItem> items) {
        String code = coupon.getCode();
        if (!coupon.canBeUsedBy(customerId)) {
            throw notValid(code); // the same as for a code that does not exist, so nobody can find it by trying
        }
        coupon.check(OrderItem.couponTotal(items));
        if (orderRepository.existsByCustomerIdAndCouponCodeAndStatusNotIn(customerId, code, CANCELLED)) {
            throw new BusinessRuleException("COUPON_ALREADY_USED", "You already used the coupon " + code + ".");
        }
        if (countUses(coupon) >= coupon.getMaxUses()) {
            throw new BusinessRuleException("COUPON_USED_UP", "The coupon " + code + " is used up.");
        }
    }

    /** We count the orders. So there is no second number that could be wrong after a cancelled order. */
    @Transactional(readOnly = true)
    public long countUses(Coupon coupon) {
        return orderRepository.countByCouponCodeAndStatusNotIn(coupon.getCode(), CANCELLED);
    }

    /** For the admin. The days are for the last day of the coupon. */
    @Transactional(readOnly = true)
    public Page<Coupon> list(String text, ListOptions options, int page, int size) {
        LocalDate from = options.from() == null ? LocalDate.of(1000, 1, 1) : options.from(); // the first day in MySQL
        LocalDate to = options.to() == null ? LocalDate.of(9999, 12, 31) : options.to();
        Sort sort = options.toSort(Sort.by("id").descending(), "id", "code", "minimumTotal", "lastDay");
        return couponRepository.findByCodeContainingIgnoreCaseAndLastDayBetween(
                text.strip(), from, to, PageRequest.of(page, size, sort));
    }

    /** customerId is empty if the coupon is for all customers. */
    @Transactional
    public Coupon create(String code, String customerId, String category, Integer percent, BigDecimal amount,
                         BigDecimal minimumTotal, int maxUses, LocalDate firstDay, LocalDate lastDay) {
        String upperCode = code.toUpperCase(Locale.ROOT);
        if (couponRepository.existsByCode(upperCode)) {
            throw new BusinessRuleException("COUPON_ALREADY_EXISTS", "There is already a coupon " + upperCode + ".");
        }
        String onlyCategory = category == null || category.isBlank() ? null : findCategory(category.strip());
        Coupon coupon = new Coupon(upperCode, onlyCategory, percent, amount, minimumTotal, maxUses, firstDay, lastDay);
        if (customerId != null && !customerId.isBlank()) {
            coupon.reserveFor(customerId.strip());
        }
        return couponRepository.save(coupon);
    }

    @Transactional
    public Coupon stop(Long id, Long version) {
        Coupon coupon = findForChange(id, version);
        coupon.stop();
        return couponRepository.saveAndFlush(coupon); // flush now, so the answer has the new version
    }

    @Transactional
    public Coupon start(Long id, Long version) {
        Coupon coupon = findForChange(id, version);
        coupon.start();
        return couponRepository.saveAndFlush(coupon);
    }

    /** A coupon for a category that does not exist would fit no product. "bakery" is fine, we save it as "Bakery". */
    private String findCategory(String name) {
        return productClient.getCategoryNames().stream()
                .filter(category -> category.equalsIgnoreCase(name))
                .findFirst()
                .orElseThrow(() -> new BusinessRuleException("COUPON_CATEGORY_UNKNOWN",
                        "There is no category " + name + "."));
    }

    private BusinessRuleException notValid(String code) {
        return new BusinessRuleException("COUPON_NOT_VALID", "The coupon " + code + " is not valid.");
    }

    private Coupon findForChange(Long id, Long version) {
        Coupon coupon = couponRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Coupon " + id + " was not found."));
        if (!coupon.getVersion().equals(version)) {
            throw new BusinessRuleException("STALE_VERSION", "This coupon was just changed. Please read it again.");
        }
        return coupon;
    }
}
