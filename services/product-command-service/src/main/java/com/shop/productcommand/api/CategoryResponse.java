package com.shop.productcommand.api;

import com.shop.productcommand.application.CategoryWithCount;
import com.shop.productcommand.domain.Category;

/** products: how many products have this category, also drafts and retired ones. */
public record CategoryResponse(Long id, String name, long products) {

    public static CategoryResponse from(CategoryWithCount category) {
        return new CategoryResponse(category.id(), category.name(), category.products());
    }

    /** A new category has no products, and one with products cannot get a new name. */
    public static CategoryResponse withoutProducts(Category category) {
        return new CategoryResponse(category.getId(), category.getName(), 0);
    }
}
