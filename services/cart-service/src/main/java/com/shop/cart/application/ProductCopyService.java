package com.shop.cart.application;

import com.shop.cart.domain.ProductCopy;
import com.shop.events.ProductEvent;
import org.springframework.stereotype.Service;

/** Keeps our product copies up to date. */
@Service
public class ProductCopyService {

    private final ProductCopyRepository productCopyRepository;

    public ProductCopyService(ProductCopyRepository productCopyRepository) {
        this.productCopyRepository = productCopyRepository;
    }

    /**
     * Kafka can deliver old events again, so we skip a version that is older than ours. The same version is fine:
     * so we can read all events again when our copy gets a new field.
     */
    public void apply(ProductEvent event) {
        boolean isOld = productCopyRepository.find(event.getProductId())
                .filter(existing -> existing.version() > event.getVersion())
                .isPresent();
        if (isOld) {
            return;
        }
        productCopyRepository.save(new ProductCopy(event.getProductId(), event.getSku(), event.getName(),
                event.getPrice(), event.getCurrency(), event.getStatus(), event.getVersion(),
                event.getPhotoId()));
    }
}
