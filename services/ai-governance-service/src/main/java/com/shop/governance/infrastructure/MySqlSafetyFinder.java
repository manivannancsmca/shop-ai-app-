package com.shop.governance.infrastructure;

import com.shop.governance.application.SafetyFinder;
import com.shop.governance.domain.SearchText;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/** Counts first, because then we know the fastest way to find the rows of the page. */
@Component
public class MySqlSafetyFinder implements SafetyFinder {

    private static final int MANY_ROWS = 1000;

    private final JdbcClient jdbcClient;

    public MySqlSafetyFinder(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public Page<String> findBlocks(String text, String guardrail, Pageable page) {
        Rules rules = new Rules(text);
        rules.addIfPresent("guardrail = ?", guardrail);
        return find("guardrail_blocks", rules, page);
    }

    @Override
    public Page<String> findPickedAnswers(String text, Boolean good, Pageable page) {
        Rules rules = new Rules(text);
        if (good == null) {
            rules.texts.add("good is null");
        }
        rules.addIfPresent("good = ?", good);
        // With this index, MySQL would jump to thousands of single rows to read their text. Reading all is faster
        String table = text.isBlank() ? "picked_answers" : "picked_answers ignore index (idx_picked_answers_good)";
        return find(table, rules, page);
    }

    @Override
    public Page<String> findToolCalls(String text, String result, String customerId, Pageable page) {
        Rules rules = new Rules(text);
        rules.addIfPresent("result = ?", result);
        rules.addIfPresent("customer_id = ?", customerId);
        return find("tool_calls", rules, page);
    }

    private Page<String> find(String table, Rules rules, Pageable page) {
        String tableAndRules = table + " where " + String.join(" and ", rules.texts);
        List<Object> values = new ArrayList<>(rules.values);
        long total = jdbcClient.sql("select count(*) from " + tableAndRules)
                .params(values).query(Long.class).single();
        if (page.getOffset() >= total) {
            return new PageImpl<>(List.of(), page, total);
        }
        // Many rows: we read from the newest row back and soon have enough. Few rows: that would take long, so MySQL
        // finds all of them first and then sorts them. The "+ interval 0 second" stops it from using the index
        String order = total > MANY_ROWS ? "occurred_at desc" : "occurred_at + interval 0 second desc";
        values.add(page.getPageSize());
        values.add(page.getOffset());
        List<String> ids = jdbcClient
                .sql("select event_id from " + tableAndRules + " order by " + order + ", event_id desc limit ? offset ?")
                .params(values).query(String.class).list();
        return new PageImpl<>(ids, page, total);
    }

    /** The rules after "where" and the values for their question marks. */
    private static class Rules {

        private final List<String> texts = new ArrayList<>(List.of("true"));
        private final List<Object> values = new ArrayList<>();

        Rules(String text) {
            for (byte[] value : SearchText.toLikeValues(text)) {
                texts.add("search_text like ? escape '!'");
                values.add(value);
            }
        }

        void addIfPresent(String rule, Object value) {
            if (value != null) {
                texts.add(rule);
                values.add(value);
            }
        }
    }
}
