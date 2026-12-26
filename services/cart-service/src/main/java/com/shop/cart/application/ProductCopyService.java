package com.shop.cart.application;

import com.shop.cart.domain.ProductCopy;
import com.shop.events.ProductEvent;
import org.springframework.stereotype.Service;

/** Keeps our product copies up to date, and sees when a product gets cheaper. */
@Service
public class ProductCopyService {

    private final ProductCopyRepository productCopyRepository;
    private final WishlistRepository wishlistRepository;
    private final PriceDropSender priceDropSender;

    public ProductCopyService(ProductCopyRepository productCopyRepository, WishlistRepository wishlistRepository,
                              PriceDropSender priceDropSender) {
        this.productCopyRepository = productCopyRepository;
        this.wishlistRepository = wishlistRepository;
        this.priceDropSender = priceDropSender;
    }

    /**
     * Kafka can deliver old events again, so we skip a version that is older than ours. The same version is fine:
     * so we can read all events again when our copy gets a new field.
     */
    public void apply(ProductEvent event) {
        ProductCopy before = productCopyRepository.find(event.getProductId()).orElse(null);
        if (before != null && before.version() > event.getVersion()) {
            return;
        }
        ProductCopy now = new ProductCopy(event.getProductId(), event.getSku(), event.getName(),
                event.getPrice(), event.getCurrency(), event.getStatus(), event.getVersion(),
                event.getPhotoId());

        // Send first, save last. If we crash in between, Kafka gives us the event again, and we still know the old price
        if (before != null && now.canBeBought() && now.price().compareTo(before.price()) < 0) {
            for (String customerId : wishlistRepository.findCustomersWith(now.id())) {
                priceDropSender.send(customerId, before, now);
            }
        }
        productCopyRepository.save(now);
    }
}
