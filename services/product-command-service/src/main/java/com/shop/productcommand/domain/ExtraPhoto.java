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
    private int position; // a small number comes first

    protected ExtraPhoto() {
        // JPA needs an empty constructor
    }

    public ExtraPhoto(Long productId, String photoId, int position) {
        this.productId = productId;
        this.photoId = photoId;
        this.position = position;
    }

    public Long getProductId() {
        return productId;
    }

    public String getPhotoId() {
        return photoId;
    }

    public int getPosition() {
        return position;
    }

    public void setPosition(int position) {
        this.position = position;
    }
}
