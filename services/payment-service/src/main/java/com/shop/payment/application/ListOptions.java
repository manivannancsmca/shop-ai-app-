package com.shop.payment.application;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/**
 * What an admin can choose in every list: only some days or prices, and the column that sorts the list. All of it can be missing.
 * @param from the first day. @param to the last day, it is included
 * @param sort a column, for example "total". Null means the usual order
 * @param desc true: the biggest, the newest or the last letter comes first
 * @param minPrice the lowest amount. @param maxPrice the highest amount. Both are included.
 *   @Digits also stops numbers like 1e400: written out, they need much memory
 */
public record ListOptions(LocalDate from, LocalDate to, String sort, Boolean desc,
                          @DecimalMin("0") @Digits(integer = 10, fraction = 2) BigDecimal minPrice,
                          @DecimalMin("0") @Digits(integer = 10, fraction = 2) BigDecimal maxPrice) {

    /** The usual list. */
    public static final ListOptions NONE = new ListOptions(null, null, null, false, null, null);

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
}
