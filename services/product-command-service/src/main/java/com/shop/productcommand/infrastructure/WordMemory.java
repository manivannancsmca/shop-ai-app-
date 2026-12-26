package com.shop.productcommand.infrastructure;

import org.springframework.jdbc.core.simple.JdbcClient;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * All different words of one list, in the memory of this service. Even 100,000 texts have only some thousand different
 * words, so looking through all of them takes a moment. New words come in after one second.
 */
class WordMemory {

    private static final Duration LOOK_FOR_NEW_WORDS_EVERY = Duration.ofSeconds(1);
    /** Then the deleted words go away here too. */
    private static final Duration LOAD_ALL_EVERY = Duration.ofHours(1);
    /** A transaction with a lower id can end later than one with a higher id, so we read the last ids again. */
    private static final int READ_AGAIN = 1000;

    private final JdbcClient jdbcClient;
    private final String table;

    private Map<Long, String> words = new HashMap<>();
    private long lastId;
    private Instant loadedAllAt = Instant.MIN;
    private Instant lookedAt = Instant.MIN;
    /** A copy for the readers, so a search never waits for another search. */
    private volatile List<Map.Entry<Long, String>> copy = List.of();

    WordMemory(JdbcClient jdbcClient, String table) {
        this.jdbcClient = jdbcClient;
        this.table = table;
    }

    /** The ids of all words that contain this part. */
    List<Long> find(String part) {
        lookForNewWords();
        List<Long> ids = new ArrayList<>();
        for (Map.Entry<Long, String> word : copy) {
            if (word.getValue().contains(part)) {
                ids.add(word.getKey());
            }
        }
        return ids;
    }

    private synchronized void lookForNewWords() {
        Instant now = Instant.now();
        if (now.isBefore(lookedAt.plus(LOOK_FOR_NEW_WORDS_EVERY))) {
            return;
        }
        if (now.isAfter(loadedAllAt.plus(LOAD_ALL_EVERY))) {
            words = new HashMap<>();
            lastId = 0;
            loadedAllAt = now;
        }
        int before = words.size();
        jdbcClient.sql("select id, word from " + table + " where id > ?")
                .param(lastId - READ_AGAIN)
                .query(row -> {
                    words.put(row.getLong("id"), new String(row.getBytes("word"), StandardCharsets.UTF_8));
                    lastId = Math.max(lastId, row.getLong("id"));
                });
        if (words.size() != before || before == 0) {
            copy = words.entrySet().stream().map(word -> Map.entry(word.getKey(), word.getValue())).toList();
        }
        lookedAt = now;
    }
}
