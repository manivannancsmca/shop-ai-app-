package com.shop.order.application;

import com.shop.order.domain.ShopTime;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * What an admin can choose in every list: only some days or prices, and the column that sorts the list. All of it can be missing.
 * @param from the first day. @param to the last day, it is included
 * @param sort a column, for example "total". Null means the usual order
 * @param desc true: the biggest, the newest or the last letter comes first
 * @param minPrice the lowest total of an order, or the lowest refund of a return. @param maxPrice the highest one.
 *   Both are included. @Digits also stops numbers like 1e400: written out, they need much memory
 */
public record ListOptions(LocalDate from, LocalDate to, String sort, Boolean desc,
                          @DecimalMin("0") @Digits(integer = 10, fraction = 2) BigDecimal minPrice,
                          @DecimalMin("0") @Digits(integer = 10, fraction = 2) BigDecimal maxPrice) {

    /** The usual list. */
    public static final ListOptions NONE = new ListOptions(null, null, null, false, null, null);

    /** Without "desc" in the call it is null, and that means false. */
    public ListOptions {
        desc = Boolean.TRUE.equals(desc);
    }

    /** Null means: from the beginning. */
    public Instant start() {
        return from == null ? null : ShopTime.startOf(from);
    }

    /** The first moment that does not belong to the days any more. Null means: until now. */
    public Instant end() {
        return to == null ? null : ShopTime.startOf(to.plusDays(1));
    }

    boolean contains(Instant time) {
        return (from == null || !time.isBefore(start())) && (to == null || time.isBefore(end()));
    }

    boolean containsPrice(BigDecimal price) {
        return (minPrice == null || price.compareTo(minPrice) >= 0) && (maxPrice == null || price.compareTo(maxPrice) <= 0);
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

    /** @param field the money that must be between these prices */
    <T> Specification<T> withThesePrices(String field) {
        Specification<T> rule = Specification.unrestricted();
        if (minPrice != null) {
            rule = rule.and((row, query, builder) -> builder.greaterThanOrEqualTo(row.get(field), minPrice));
        }
        if (maxPrice != null) {
            rule = rule.and((row, query, builder) -> builder.lessThanOrEqualTo(row.get(field), maxPrice));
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
}
