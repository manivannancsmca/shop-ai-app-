package com.shop.identity.application;

import com.shop.identity.domain.Role;
import com.shop.identity.domain.User;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

/** The search in the customer list of the admin. */
final class CustomerFilter {

    private CustomerFilter() {
    }

    /** Every word must be in the name or the email. A part of a word is enough. An empty text finds every customer. */
    static Specification<User> of(String text, boolean onlyBlocked) {
        return (user, query, builder) -> {
            Expression<String> nameAndEmail =
                    builder.concat(builder.concat(user.get("fullName"), " "), user.get("email"));
            List<Predicate> rules = new ArrayList<>();
            rules.add(builder.equal(user.get("role"), Role.CUSTOMER)); // admins are not in this list
            for (String word : splitWords(text)) {
                rules.add(builder.like(nameAndEmail, "%" + escape(word) + "%", '!'));
            }
            if (onlyBlocked) {
                rules.add(builder.isNotNull(user.get("blockedAt")));
            }
            return builder.and(rules.toArray(new Predicate[0]));
        };
    }

    static List<String> splitWords(String text) {
        return text.isBlank() ? List.of() : List.of(text.strip().split("\\s+"));
    }

    /** "%" and "_" have a special meaning in "like", and an email can have a "_". With "!" they are normal letters. */
    static String escape(String word) {
        return word.replaceAll("[!%_]", "!$0");
    }
}
