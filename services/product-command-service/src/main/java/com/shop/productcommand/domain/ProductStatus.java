package com.shop.productcommand.domain;

/** DRAFT -> PUBLISHED -> RETIRED */
public enum ProductStatus {
    DRAFT,      // only admins can see it
    PUBLISHED,  // customers can see and buy it
    RETIRED     // no longer sold
}
