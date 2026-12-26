package com.shop.governance.application;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/**
 * What an admin can choose in every list: only some days, and the column that sorts the list. All of it can be missing.
 * @param from the first day. @param to the last day, it is included
 * @param sort a column, for example "total". Null means the usual order
 * @param desc true: the biggest, the newest or the last letter comes first
 */
public record ListOptions(LocalDate from, LocalDate to, String sort, Boolean desc) {

    /** The usual list. */
    public static final ListOptions NONE = new ListOptions(null, null, null, false);

    /** A day starts at midnight in India, not in London. */
    private static final ZoneId SHOP_TIME = ZoneId.of("Asia/Kolkata");

    /** Without "desc" in the call it is null, and that means false. */
    public ListOptions {
        desc = Boolean.TRUE.equals(desc);
    }

    /** Null means: from the beginning. */
    public Instant start() {
        return from == null ? null : from.atStartOfDay(SHOP_TIME).toInstant();
    }

    /** The first moment that does not belong to the days any more. Null means: until now. */
    public Instant end() {
        return to == null ? null : to.plusDays(1).atStartOfDay(SHOP_TIME).toInstant();
    }

    /** @param field the time that must be in these days */
    <T> Specification<T> onTheseDays(String field) {
        Specification<T> rule = Specification.unrestricted();
        if (from != null) {
            rule = rule.and((row, query, builder) -> builder.greaterThanOrEqualTo(row.get(field), start()));
        }
        if (to != null) {
            rule = rule.and((row, query, builder) -> builder.lessThan(row.get(field), end()));
        }
        return rule;
    }

    /**
     * @param usual the order without a choice
     * @param id the last rule. Without it, two equal rows can change their places, and then a row is on two pages
     * @param columns only these are allowed, everything else is a 400
     */
    Sort toSort(Sort usual, String id, String... columns) {
        if (sort == null) {
            return usual;
        }
        if (!List.of(columns).contains(sort)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This list has no order by \"" + sort + "\".");
        }
        return Sort.by(desc ? Sort.Direction.DESC : Sort.Direction.ASC, sort, id);
    }

    /** For the lists of WordIndex. They have only one order, by the time, but it works in both directions. */
    public boolean isOldestFirst() {
        return toSort(Sort.unsorted(), "occurredAt", "occurredAt").isSorted() && !desc;
    }
}
