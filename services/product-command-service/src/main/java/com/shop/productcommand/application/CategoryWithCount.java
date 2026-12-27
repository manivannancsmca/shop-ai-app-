package com.shop.productcommand.application;

/** products: how many products have this category, also drafts and retired ones. */
public record CategoryWithCount(Long id, String name, long products) {
}
