package com.shop.productcommand.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** One more photo of a product. It has only the id of the photo, so a list of them does not load the pictures. */
@Entity
@Table(name = "extra_photos")
public class ExtraPhoto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long productId;
    private String photoId;

    protected ExtraPhoto() {
        // JPA needs an empty constructor
    }

    public ExtraPhoto(Long productId, String photoId) {
        this.productId = productId;
        this.photoId = photoId;
    }

    public Long getProductId() {
        return productId;
    }

    public String getPhotoId() {
        return photoId;
    }
}
