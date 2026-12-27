package com.shop.order.infrastructure;

import com.shop.order.application.ListOptions;
import com.shop.order.application.OrderFinder;
import com.shop.order.domain.OrderStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * There are two ways to search, because neither of them is always fast:
 * - The full-text index is fast for a rare word. For a word that is in half of all orders, sorting them takes long.
 * - Reading the orders from the newest one back is fast for a common word: we soon have enough of them.
 */
@Component
public class MySqlOrderFinder implements OrderFinder {

    private final JdbcClient jdbcClient;

    public MySqlOrderFinder(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public List<Long> findByWords(List<String> words, OrderStatus status, ListOptions options, int limit) {
        // "+" means: the word must be there. "*" means: the beginning is enough
        String query = words.stream().map(word -> "+" + word + "*").collect(Collectors.joining(" "));
        List<Long> ids = find("where match(search_text) against(? in boolean mode)", List.of(query), status, options, "", limit);
        if (ids.size() < limit) {
            // These are all of them, so we can sort them here
            return ids.stream().sorted(Comparator.reverseOrder()).toList();
        }
        // "like" and not "locate", which does not find "José" for "jose". In "like", the "_" of "w_" means any
        // letter. That is no problem, because every saved word starts with "w_"
        String everyWord = words.stream().map(word -> "concat(' ', search_text) like ?")
                .collect(Collectors.joining(" and "));
        return find("force index (primary) where " + everyWord, words.stream().map(word -> "% " + word + "%").toList(),
                status, options, "order by id desc", limit);
    }

    @Override
    public List<Long> findByTrackingNumber(String trackingNumber, OrderStatus status, ListOptions options, int limit) {
        return find("where tracking_number = ?", List.of(trackingNumber), status, options, "order by id desc", limit);
    }

    private List<Long> find(String where, List<String> values, OrderStatus status, ListOptions options,
                            String order, int limit) {
        List<Object> allValues = new ArrayList<>(values);
        String filter = "";
        if (status != null) {
            filter += " and status = ?";
            allValues.add(status.name());
        }
        if (options.from() != null) {
            filter += " and placed_at >= ?";
            allValues.add(toUtc(options.start()));
        }
        if (options.to() != null) {
            filter += " and placed_at < ?";
            allValues.add(toUtc(options.end()));
        }
        if (options.minPrice() != null) {
            filter += " and total >= ?";
            allValues.add(options.minPrice());
        }
        if (options.maxPrice() != null) {
            filter += " and total <= ?";
            allValues.add(options.maxPrice());
        }
        allValues.add(limit);
        return jdbcClient.sql("select id from orders %s %s %s limit ?".formatted(where, filter, order))
                .params(allValues)
                .query(Long.class)
                .list();
    }

    /** JPA saves every time in UTC. Without this, the database driver would use the time zone of the computer. */
    private static LocalDateTime toUtc(Instant time) {
        return LocalDateTime.ofInstant(time, ZoneOffset.UTC);
    }
}
