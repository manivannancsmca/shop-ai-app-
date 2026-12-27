package com.shop.inventory.application;

import com.shop.inventory.domain.StockItem;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

/** The search in the stock list of the admin. */
final class StockFilter {

    private StockFilter() {
    }

    /**
     * Every word must be in the name or SKU. A part of a word is enough. An empty text finds every product.
     * @param availableLessThan null means every number
     * @param onlyUnsold only products that the admin retired
     */
    static Specification<StockItem> of(String text, Integer availableLessThan, boolean onlyUnsold) {
        return (item, query, builder) -> {
            Expression<String> nameAndSku = builder.concat(builder.concat(item.get("name"), " "), item.get("sku"));
            List<Predicate> rules = new ArrayList<>();
            for (String word : splitWords(text)) {
                rules.add(builder.like(nameAndSku, "%" + escape(word) + "%", '!'));
            }
            if (availableLessThan != null) {
                rules.add(builder.lessThan(item.get("available"), availableLessThan));
            }
            if (onlyUnsold) {
                rules.add(builder.isFalse(item.get("sold")));
            }
            return builder.and(rules.toArray(new Predicate[0]));
        };
    }

    static List<String> splitWords(String text) {
        return text.isBlank() ? List.of() : List.of(text.strip().split("\\s+"));
    }

    /** "%" and "_" have a special meaning in "like". With "!" before them, they are normal letters. */
    static String escape(String word) {
        return word.replaceAll("[!%_]", "!$0");
    }
}
