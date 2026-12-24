package com.shop.assistant.application;

import com.shop.assistant.domain.ChatMessage;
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
        redis.delete(key(customerId, chatId));
    }

    private String key(String customerId, String chatId) {
        return "chat:" + customerId + ":" + chatId;
    }
}
