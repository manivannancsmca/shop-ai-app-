package com.shop.productcommand.api;

import com.shop.productcommand.domain.Product;

/** A product and one of its photos. */
public record PhotoIdResponse(Long productId, String photoId) {

    public static PhotoIdResponse from(Product product) {
        return new PhotoIdResponse(product.getId(), product.getPhotoId());
    }
}
