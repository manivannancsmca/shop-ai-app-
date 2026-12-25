package com.shop.order.infrastructure;

import com.shop.order.application.OrderFinder;
import com.shop.order.domain.OrderStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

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
    public List<Long> findByWords(List<String> words, OrderStatus status, int limit) {
        // "+" means: the word must be there. "*" means: the beginning is enough
        String query = words.stream().map(word -> "+" + word + "*").collect(Collectors.joining(" "));
        List<Long> ids = find("where match(search_text) against(? in boolean mode)", List.of(query), status, "", limit);
        if (ids.size() < limit) {
            // These are all of them, so we can sort them here
            return ids.stream().sorted(Comparator.reverseOrder()).toList();
        }
        // "like" and not "locate", which does not find "José" for "jose". In "like", the "_" of "w_" means any
        // letter. That is no problem, because every saved word starts with "w_"
        String everyWord = words.stream().map(word -> "concat(' ', search_text) like ?")
                .collect(Collectors.joining(" and "));
        return find("force index (primary) where " + everyWord, words.stream().map(word -> "% " + word + "%").toList(),
                status, "order by id desc", limit);
    }

    @Override
    public List<Long> findByTrackingNumber(String trackingNumber, OrderStatus status, int limit) {
        return find("where tracking_number = ?", List.of(trackingNumber), status, "order by id desc", limit);
    }

    private List<Long> find(String where, List<String> values, OrderStatus status, String order, int limit) {
        List<Object> allValues = new ArrayList<>(values);
        String andStatus = "";
        if (status != null) {
            andStatus = "and status = ?";
            allValues.add(status.name());
        }
        allValues.add(limit);
        return jdbcClient.sql("select id from orders %s %s %s limit ?".formatted(where, andStatus, order))
                .params(allValues)
                .query(Long.class)
                .list();
    }
}
