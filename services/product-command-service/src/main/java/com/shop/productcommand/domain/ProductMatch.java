package com.shop.productcommand.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Two products that go well together. An admin decided this, not a computer. */
@Entity
@Table(name = "product_matches")
public class ProductMatch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long firstId;
    private Long secondId;

    protected ProductMatch() {
        // JPA needs an empty constructor
    }

    /** "Bread and eggs" is the same as "eggs and bread", so the smaller id always comes first. */
    public ProductMatch(Long productId, Long otherId) {
        if (productId.equals(otherId)) {
            throw new BusinessRuleException("SAME_PRODUCT", "Choose another product.");
        }
        this.firstId = Math.min(productId, otherId);
        this.secondId = Math.max(productId, otherId);
    }

    public Long getOther(Long productId) {
        return productId.equals(firstId) ? secondId : firstId;
    }

    public Long getFirstId() {
        return firstId;
    }

    public Long getSecondId() {
        return secondId;
    }
}
