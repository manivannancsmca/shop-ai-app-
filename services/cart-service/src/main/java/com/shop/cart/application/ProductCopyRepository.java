package com.shop.cart.application;

import com.shop.cart.domain.ProductCopy;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

/** Saves the product copies in Redis, for example under the key product:1 */
@Repository
public class ProductCopyRepository {

    private final StringRedisTemplate redis;

    public ProductCopyRepository(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public Optional<ProductCopy> find(Long productId) {
        Map<String, String> fields = redis.<String, String>opsForHash().entries("product:" + productId);
        if (fields.isEmpty()) {
            return Optional.empty();
        }
        String photoId = fields.get("photoId"); // null in copies from before phase 49
        return Optional.of(new ProductCopy(
                productId,
                fields.get("sku"),
                fields.get("name"),
                new BigDecimal(fields.get("price")),
                fields.get("currency"),
                fields.get("status"),
                Long.parseLong(fields.get("version")),
                photoId == null || photoId.isEmpty() ? null : photoId));
    }

    /** Redis cannot save null. Without a photo we save an empty text, and it also replaces an old photo id. */
    public void save(ProductCopy product) {
        redis.opsForHash().putAll("product:" + product.id(), Map.of(
                "sku", product.sku(),
                "name", product.name(),
                "price", product.price().toPlainString(),
                "currency", product.currency(),
                "status", product.status(),
                "version", String.valueOf(product.version()),
                "photoId", product.photoId() == null ? "" : product.photoId()));
    }
}
