package com.shop.productcommand.api;

import com.shop.productcommand.application.ProductCommandService;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

/** The photos for the website. Everybody can load them. */
@RestController
public class ProductPhotoController {

    private final ProductCommandService productCommandService;

    public ProductPhotoController(ProductCommandService productCommandService) {
        this.productCommandService = productCommandService;
    }

    /** A photo never changes, so the browser can keep it for a year and does not ask again. */
    @GetMapping("/api/product-photos/{photoId}")
    public ResponseEntity<byte[]> get(@PathVariable String photoId) {
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable())
                .body(productCommandService.getPhoto(photoId));
    }
}
