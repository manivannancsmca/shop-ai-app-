package com.shop.productcommand.infrastructure;

import com.shop.productcommand.application.Found;
import com.shop.productcommand.application.ListOptions;
import com.shop.productcommand.domain.SearchText;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Like the index at the end of a book: one table has every word once, and a second table ("hits") says which rows have
 * this word. So MySQL finds "caramel" without reading all texts. A part of a word works too, see WordMemory.
 */
@Component
public class WordIndex {

    private static final int MAX_RESULTS = 1000;
    /** Up to this number of rows, it is faster to take them all. For more, we go from the newest row back. */
    private static final int FEW_ROWS = 5000;
    /** The same for a part of many words, for example "ka". Going back is slower for it, so we take more rows. */
    private static final int FEW_ROWS_FOR_MANY_WORDS = 20_000;
    /** If more words than this have the part, it is faster to read the text of a row than its hits. */
    private static final int FEW_WORDS = 100;

    private final JdbcClient jdbcClient;
    private final Map<String, WordMemory> memories = new ConcurrentHashMap<>();

    public WordIndex(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    /**
     * A table with a search.
     * @param id what a search returns. number: the row_no in the hits. time: usually the newest row comes first
     * @param newestIndex an index that starts with the time. numberIndex: one that starts with the number.
     *                    Both have all columns that the search needs, so MySQL does not read the long texts
     * @param words the table with the words
     * @param hits a word can be in one of these
     */
    public record SearchTable(String name, String id, String number, String time, String newestIndex,
                              String numberIndex, String words, List<Hits> hits, List<String> textColumns) {
    }

    /**
     * @param column the column of the searched table that is the row_no in these hits
     */
    public record Hits(String table, String column) {
    }

    /** What the admin chose besides the words, for example only the hidden reviews. */
    public static class Filter {

        private final List<String> rules = new ArrayList<>();
        private final List<Object> values = new ArrayList<>();
        private ListOptions options = ListOptions.NONE;
        private String index;

        /** @param index starts with the column of this rule, and then has the order of the list */
        public Filter add(String rule, String index, Object... values) {
            this.rules.add(rule);
            this.values.addAll(List.of(values));
            this.index = index;
            return this;
        }

        /** The days, and if the oldest row comes first. All indexes have the time, so they work for this too. */
        public Filter add(ListOptions options) {
            this.options = options;
            return this;
        }
    }

    /** A word of the search, and the ids of all saved words that contain it. */
    private record Part(String text, List<Long> wordIds) {

        String idList() {
            return wordIds.stream().map(String::valueOf).collect(Collectors.joining(","));
        }
    }

    /** Call it inside the transaction that saves the row. */
    public void add(String wordTable, String hitTable, long row, byte[] searchText) {
        List<byte[]> words = SearchText.toWords(searchText);
        if (words.isEmpty()) {
            return;
        }
        List<String> known = jdbcClient.sql("select hex(word) from " + wordTable + " where word in (:words)")
                .param("words", words).query(String.class).list();
        for (byte[] word : words) {
            if (!known.contains(HexFormat.of().withUpperCase().formatHex(word))) {
                // "ignore", because another transaction can save the same word now
                jdbcClient.sql("insert ignore into " + wordTable + " (word) values (?)").param(word).update();
            }
        }
        jdbcClient.sql("insert ignore into " + hitTable + " (word_id, row_no) select id, :row from " + wordTable
                + " where word in (:words)").param("row", row).param("words", words).update();
    }

    public <T> Found<T> find(SearchTable table, String text, Filter filter, int page, int size, Class<T> idType) {
        addDays(table, filter);
        List<Part> parts = new ArrayList<>();
        for (String word : longestFirst(SearchText.toSearchWords(text))) {
            List<Long> wordIds = memories.computeIfAbsent(table.words(), name -> new WordMemory(jdbcClient, name)).find(word);
            if (wordIds.isEmpty()) {
                return new Found<>(List.of(), page, size, 0, false);
            }
            parts.add(new Part(word, wordIds));
        }
        if (parts.isEmpty()) {
            long total = jdbcClient.sql("select count(*) from " + newestRows(table, filter) + where(filter.rules))
                    .params(filter.values).query(Long.class).single();
            return new Found<>(readNewest(table, filter, parts, size, (long) page * size, idType), page, size, total, false);
        }

        boolean isOneWordOnly = parts.size() == 1 && filter.rules.isEmpty();
        long first = (long) page * size;
        Part rare = null;
        for (Part part : parts) {
            if (part.wordIds().size() > FEW_ROWS) {
                continue; // surely in many rows
            }
            int few = part.wordIds().size() == 1 || isOneWordOnly ? FEW_ROWS : FEW_ROWS_FOR_MANY_WORDS;
            int hits = count("count(*)", table, part, few);
            if (hits == 0) {
                return new Found<>(List.of(), page, size, 0, false);
            }
            if (hits <= few) {
                rare = part;
                break;
            }
            // A row can have two of the words, so here we count the rows and not the hits
            if (isOneWordOnly && first + size <= MAX_RESULTS && count("count(distinct row_no)", table, part, few) > MAX_RESULTS) {
                // We know that there are more than 1000, so we need only the rows of this page
                return new Found<>(readNewest(table, filter, parts, size, first, idType), page, size, MAX_RESULTS, true);
            }
        }
        int limit = MAX_RESULTS + 1; // one more, so we know if there are more
        List<T> ids = rare == null
                ? readNewest(table, filter, parts, limit, 0, idType)
                : readFew(table, filter, parts, rare, limit, idType);
        int total = Math.min(ids.size(), MAX_RESULTS);
        int from = (int) Math.min(first, total);
        return new Found<>(ids.subList(from, Math.min(from + size, total)), page, size, total, ids.size() > MAX_RESULTS);
    }

    private static void addDays(SearchTable table, Filter filter) {
        if (filter.options.from() != null) {
            filter.rules.add(table.time() + " >= ?");
            filter.values.add(toUtc(filter.options.start()));
        }
        if (filter.options.to() != null) {
            filter.rules.add(table.time() + " < ?");
            filter.values.add(toUtc(filter.options.end()));
        }
    }

    /** JPA saves every time in UTC. Without this, the database driver would use the time zone of the computer. */
    private static LocalDateTime toUtc(Instant time) {
        return LocalDateTime.ofInstant(time, ZoneOffset.UTC);
    }

    private int count(String what, SearchTable table, Part part, int max) {
        return jdbcClient.sql("select " + what + " from (" + rowsWith(table, part, max + 1) + ") hits")
                .query(Integer.class).single();
    }

    private static String rowsWith(SearchTable table, Part part, int limit) {
        return table.hits().stream().map(hits -> {
            boolean isDirect = hits.column().equals(table.number());
            String from = isDirect
                    ? "select h.row_no from " + hits.table() + " h"
                    : "select t." + table.number() + " as row_no from " + hits.table() + " h straight_join " + table.name()
                            + " t on t." + hits.column() + " = h.row_no";
            return "(" + from + " where h.word_id in (" + part.idList() + ") limit " + limit + ")";
        }).collect(Collectors.joining(" union all "));
    }

    /** Takes all rows with the rare word, and then checks the other rules. */
    private <T> List<T> readFew(SearchTable table, Filter filter, List<Part> parts, Part rare, int limit, Class<T> idType) {
        List<Part> others = parts.stream().filter(part -> part != rare).toList();
        return read("(select distinct row_no from (" + rowsWith(table, rare, FEW_ROWS_FOR_MANY_WORDS) + ") hits) few straight_join "
                        + table.name() + " force index (" + table.numberIndex() + ") on " + table.number() + " = few.row_no",
                table, filter, others, limit, 0, idType);
    }

    /** Goes from the newest row back, until there are enough. Or from the oldest row on, if the admin wants it. */
    private <T> List<T> readNewest(SearchTable table, Filter filter, List<Part> parts, int limit, long offset, Class<T> idType) {
        return read(newestRows(table, filter), table, filter, parts, limit, offset, idType);
    }

    private static String newestRows(SearchTable table, Filter filter) {
        String index = filter.index == null ? table.newestIndex() : filter.index;
        return table.name() + " force index (" + index + ")";
    }

    private <T> List<T> read(String from, SearchTable table, Filter filter, List<Part> parts, int limit, long offset,
                             Class<T> idType) {
        List<String> rules = new ArrayList<>(filter.rules);
        List<Object> values = new ArrayList<>(filter.values);
        for (Part part : parts) {
            List<String> places = new ArrayList<>();
            if (part.wordIds().size() <= FEW_WORDS) {
                // "limit 1" stops MySQL from turning this around and starting with all hits. For more than one word, it is
                // faster to go through the few words of the row. Without "force", MySQL sometimes takes the wrong index
                String index = part.wordIds().size() == 1 ? "primary" : "row_no";
                table.hits().forEach(hits -> places.add("(select 1 from " + hits.table()
                        + " h force index (" + index + ") where h.word_id in (" + part.idList()
                        + ") and h.row_no = " + table.name() + "." + hits.column() + " limit 1) = 1"));
            } else {
                table.textColumns().forEach(column -> {
                    places.add(column + " like ? escape '!'");
                    values.add(SearchText.toLikeValue(part.text()));
                });
            }
            rules.add("(" + String.join(" or ", places) + ")");
        }
        values.add(limit);
        values.add(offset);
        String direction = filter.options.isOldestFirst() ? " asc" : " desc";
        return jdbcClient.sql("select " + table.id() + " from " + from + where(rules) + " order by " + table.time()
                + direction + ", " + table.id() + direction + " limit ? offset ?").params(values).query(idType).list();
    }

    private static String where(List<String> rules) {
        return rules.isEmpty() ? "" : " where " + String.join(" and ", rules);
    }

    /** A long word is often rare, so we try it first. */
    private static List<String> longestFirst(List<String> words) {
        return words.stream().sorted(Comparator.comparingInt(String::length).reversed()).toList();
    }
}
