package com.shop.productcommand.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** The JPEG file of a product photo. It never changes: a new photo gets a new id. */
@Entity
@Table(name = "product_photos")
public class ProductPhoto {

    @Id
    private String id;

    private byte[] data;
    private Instant createdAt;

    protected ProductPhoto() {
        // JPA needs an empty constructor
    }

    public ProductPhoto(byte[] data) {
        this.id = UUID.randomUUID().toString();
        this.data = data;
        this.createdAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public byte[] getData() {
        return data;
    }
}
