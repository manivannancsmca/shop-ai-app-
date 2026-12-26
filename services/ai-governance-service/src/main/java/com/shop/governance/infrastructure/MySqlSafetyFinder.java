package com.shop.governance.infrastructure;

import com.shop.governance.application.Found;
import com.shop.governance.application.ListOptions;
import com.shop.governance.application.SafetyFinder;
import com.shop.governance.infrastructure.WordIndex.Filter;
import com.shop.governance.infrastructure.WordIndex.Hits;
import com.shop.governance.infrastructure.WordIndex.SearchTable;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.util.List;

/** Knows the tables of the page "AI safety". The search itself is in WordIndex. */
@Component
public class MySqlSafetyFinder implements SafetyFinder {

    private static final SearchTable BLOCKS = table("guardrail_blocks", "block");
    private static final SearchTable PICKED_ANSWERS = table("picked_answers", "picked_answer");
    private static final SearchTable TOOL_CALLS = table("tool_calls", "tool_call");

    private final WordIndex wordIndex;
    private final JdbcClient jdbcClient;

    public MySqlSafetyFinder(WordIndex wordIndex, JdbcClient jdbcClient) {
        this.wordIndex = wordIndex;
        this.jdbcClient = jdbcClient;
    }

    @Override
    public Found<String> findBlocks(String text, String guardrail, ListOptions options, int page, int size) {
        Filter filter = new Filter();
        if (guardrail != null) {
            filter.add("guardrail = ?", "idx_guardrail_blocks_guardrail", guardrail);
        }
        return wordIndex.find(BLOCKS, text, filter.add(options), page, size, String.class);
    }

    @Override
    public Found<String> findPickedAnswers(String text, Boolean good, ListOptions options, int page, int size) {
        Filter filter = good == null
                ? new Filter().add("good is null", "idx_picked_answers_decision")
                : new Filter().add("good = ?", "idx_picked_answers_decision", good);
        return wordIndex.find(PICKED_ANSWERS, text, filter.add(options), page, size, String.class);
    }

    @Override
    public Found<String> findToolCalls(String text, String result, String customerId, ListOptions options, int page, int size) {
        Filter filter = new Filter();
        if (result != null) {
            filter.add("result = ?", "idx_tool_calls_result", result);
        }
        if (customerId != null) { // the last one, because a customer has only few calls
            filter.add("customer_id = ?", "idx_tool_calls_customer", customerId);
        }
        return wordIndex.find(TOOL_CALLS, text, filter.add(options), page, size, String.class);
    }

    @Override
    public void addBlock(String id, byte[] searchText) {
        add("guardrail_blocks", "block", id, searchText);
    }

    @Override
    public void addPickedAnswer(String id, byte[] searchText) {
        add("picked_answers", "picked_answer", id, searchText);
    }

    @Override
    public void addToolCall(String id, byte[] searchText) {
        add("tool_calls", "tool_call", id, searchText);
    }

    private void add(String table, String name, String id, byte[] searchText) {
        long number = jdbcClient.sql("select number from " + table + " where event_id = ?")
                .param(id).query(Long.class).single();
        wordIndex.add(name + "_words", name + "_hits", number, searchText);
    }

    @Override
    public void deleteUnusedWords() {
        for (String name : List.of("block", "picked_answer", "tool_call")) {
            jdbcClient.sql("delete from " + name + "_words where not exists (select 1 from " + name
                    + "_hits h where h.word_id = " + name + "_words.id)").update();
        }
    }

    private static SearchTable table(String name, String words) {
        return new SearchTable(name, "event_id", "number", "occurred_at", "idx_" + name + "_newest",
                "idx_" + name + "_number", words + "_words", List.of(new Hits(words + "_hits", "number")),
                List.of("search_text"));
    }
}
