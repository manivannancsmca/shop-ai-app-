package com.shop.assistant.application;

import com.shop.assistant.domain.ChatMessage;
import com.shop.assistant.domain.RatedAnswer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.List;

/**
 * Remembers the last messages of a chat in Redis. A model has no memory: we must send the old messages
 * again with every question. The customer id is part of the key, so nobody can read the chat of another customer.
 */
@Repository
public class ChatRepository {

    private static final int MAX_MESSAGES = 6; // more messages cost more tokens and time

    private final StringRedisTemplate redis;
    private final Duration validFor;

    public ChatRepository(StringRedisTemplate redis, @Value("${assistant.chat-valid-for}") Duration validFor) {
        this.redis = redis;
        this.validFor = validFor;
    }

    public List<ChatMessage> find(String customerId, String chatId) {
        return redis.opsForList().range(key(customerId, chatId), 0, -1).stream()
                .map(line -> new ChatMessage(line.startsWith("C"), line.substring(1)))
                .toList();
    }

    /** The first letter says who wrote it: C = customer, A = assistant. */
    public void add(String customerId, String chatId, String question, String answer) {
        String key = key(customerId, chatId);
        redis.opsForList().rightPushAll(key, "C" + question, "A" + answer);
        redis.opsForList().trim(key, -MAX_MESSAGES, -1); // keep only the newest
        redis.expire(key, validFor);
    }

    public void delete(String customerId, String chatId) {
        redis.delete(List.of(key(customerId, chatId), productsKey(customerId, chatId), answersKey(customerId, chatId)));
    }

    /** The names on the product cards of the last answer. We need them for "I want to buy it". */
    public List<String> findLastProducts(String customerId, String chatId) {
        return redis.opsForList().range(productsKey(customerId, chatId), 0, -1);
    }

    public void saveLastProducts(String customerId, String chatId, List<String> names) {
        String key = productsKey(customerId, chatId);
        redis.delete(key);
        redis.opsForList().rightPushAll(key, names);
        redis.expire(key, validFor);
    }

    /** Remembers an answer until the customer rates it. The question becomes one line, the answer comes after it. */
    public void saveAnswer(String customerId, String chatId, String answerId, RatedAnswer answer) {
        String key = answersKey(customerId, chatId);
        String question = answer.question().replaceAll("\\s+", " ");
        redis.opsForHash().put(key, answerId, question + "\n" + answer.answer());
        redis.expire(key, validFor);
    }

    /** Reads the answer and deletes it, so it can be rated only once. Returns null if it is not there. */
    public RatedAnswer takeAnswer(String customerId, String chatId, String answerId) {
        String key = answersKey(customerId, chatId);
        String text = (String) redis.opsForHash().get(key, answerId);
        // Two clicks at the same moment: only one of them really deletes it
        if (text == null || redis.opsForHash().delete(key, answerId) == 0) {
            return null;
        }
        String[] parts = text.split("\n", 2);
        return new RatedAnswer(parts[0], parts[1]);
    }

    private String answersKey(String customerId, String chatId) {
        return "chat-answers:" + customerId + ":" + chatId;
    }

    private String productsKey(String customerId, String chatId) {
        return "chat-products:" + customerId + ":" + chatId;
    }

    private String key(String customerId, String chatId) {
        return "chat:" + customerId + ":" + chatId;
    }
}
