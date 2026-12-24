package com.shop.order.domain;

/** What happened in a visit. The website sends each step at most once for each visit. */
public enum VisitStep {
    VISIT,        // somebody opened the shop
    PRODUCT_VIEW, // ... and looked at a product
    ADD_TO_CART   // ... and put something into the cart
}
