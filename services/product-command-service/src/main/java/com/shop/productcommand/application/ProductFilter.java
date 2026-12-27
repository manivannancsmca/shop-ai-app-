package com.shop.productcommand.application;

import com.shop.productcommand.domain.Product;
import com.shop.productcommand.domain.ProductStatus;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * The search in the product list of the admin. MySQL reads every product for it. That is fast enough,
 * because a shop has only some thousand products. The customers search in Elasticsearch.
 */
final class ProductFilter {

    private ProductFilter() {
    }

    /**
     * Every word must be in the name, SKU, brand or category. A part of a word is enough.
     * An empty text finds every product. A null status means every status.
     */
    static Specification<Product> of(String text, ProductStatus status) {
        return (product, query, builder) -> {
            Expression<String> allText = product.get("name");
            for (Expression<String> next : List.<Expression<String>>of(
                    product.get("sku"), product.get("brand"), product.join("category").get("name"))) {
                allText = builder.concat(builder.concat(allText, " "), next);
            }
            List<Predicate> rules = new ArrayList<>();
            for (String word : splitWords(text)) {
                rules.add(builder.like(allText, "%" + escape(word) + "%", '!'));
            }
            if (status != null) {
                rules.add(builder.equal(product.get("status"), status));
            }
            return builder.and(rules.toArray(new Predicate[0]));
        };
    }

    /** Both prices are included. Null means no limit. */
    static Specification<Product> ofPrice(BigDecimal min, BigDecimal max) {
        return (product, query, builder) -> {
            List<Predicate> rules = new ArrayList<>();
            if (min != null) {
                rules.add(builder.greaterThanOrEqualTo(product.get("price"), min));
            }
            if (max != null) {
                rules.add(builder.lessThanOrEqualTo(product.get("price"), max));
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
