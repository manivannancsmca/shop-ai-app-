package com.shop.inventory.application;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * The column that sorts a list of the admin.
 * @param sort a column, for example "available". Null means the usual order
 * @param desc true: the biggest number or the last letter comes first
 */
public record ListOptions(String sort, Boolean desc) {

    /** Without "desc" in the call it is null, and that means false. */
    public ListOptions {
        desc = Boolean.TRUE.equals(desc);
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
