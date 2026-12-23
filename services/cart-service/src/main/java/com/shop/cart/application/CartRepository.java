package com.shop.cart.application;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.Collection;
import java.util.Map;
import java.util.TreeMap;

/**
 * Saves carts in Redis. A cart is a Redis "hash", which is like a small Java map:
 * cart:customer:5f3a...  ->  { "1": "2", "7": "1" }   (product id -> quantity)
 */
@Repository
public class CartRepository {

    private final StringRedisTemplate redis;

    public CartRepository(StringRedisTemplate redis) {
        this.redis = redis;
    }

    /** Product id and quantity, sorted by product id. An unknown cart is just empty. */
    public Map<Long, Integer> find(String cartId) {
        Map<Long, Integer> quantities = new TreeMap<>();
        redis.<String, String>opsForHash().entries(key(cartId)).forEach((productId, quantity) ->
                quantities.put(Long.valueOf(productId), Integer.valueOf(quantity)));
        return quantities;
    }

    /** Every change starts the time again, so a cart that is used does not expire. */
    public void setQuantity(String cartId, Long productId, int quantity, Duration validFor) {
        redis.opsForHash().put(key(cartId), productId.toString(), String.valueOf(quantity));
        redis.expire(key(cartId), validFor);
    }

    public void removeItems(String cartId, Collection<Long> productIds) {
        Object[] fields = productIds.stream().map(String::valueOf).toArray();
        redis.opsForHash().delete(key(cartId), fields);
    }

    public void delete(String cartId) {
        redis.delete(key(cartId));
    }

    private String key(String cartId) {
        return "cart:" + cartId;
    }
}
