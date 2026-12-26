package com.shop.cart.application;

import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Saves the wishlists in Redis. A wishlist is a "sorted set": every product is in it only once,
 * and has a number for the order. Our number is the time, so we can show the newest product first.
 * There is no expiry time, because a customer wants to find the products again after months.
 */
@Repository
public class WishlistRepository {

    private static final String PREFIX = "wishlist:";

    private final StringRedisTemplate redis;

    public WishlistRepository(StringRedisTemplate redis) {
        this.redis = redis;
    }

    /** The product ids, the newest first. */
    public List<Long> find(String customerId) {
        Set<String> productIds = redis.opsForZSet().reverseRange(key(customerId), 0, -1);
        return productIds.stream().map(Long::valueOf).toList();
    }

    /**
     * The ids of all customers who have this product on their wishlist. It looks into every wishlist, but a price
     * does not change often. "scan" reads the keys in small steps, so Redis can answer others in between.
     */
    public Set<String> findCustomersWith(Long productId) {
        Set<String> customerIds = new HashSet<>(); // a set, because "scan" can give the same key twice
        ScanOptions allWishlists = ScanOptions.scanOptions().match(PREFIX + "*").count(100).build();
        try (Cursor<String> keys = redis.scan(allWishlists)) {
            while (keys.hasNext()) {
                String key = keys.next();
                if (redis.opsForZSet().score(key, productId.toString()) != null) {
                    customerIds.add(key.substring(PREFIX.length()));
                }
            }
        }
        return customerIds;
    }

    /** A product that is already there keeps its old place. */
    public void add(String customerId, Long productId) {
        redis.opsForZSet().addIfAbsent(key(customerId), productId.toString(), System.currentTimeMillis());
    }

    public void remove(String customerId, Long productId) {
        redis.opsForZSet().remove(key(customerId), productId.toString());
    }

    private String key(String customerId) {
        return PREFIX + customerId;
    }

    public void delete(String customerId) {
        redis.delete(key(customerId));
    }
}
