package com.shop.productcommand.api;

import com.shop.productcommand.application.ProductCommandService;
import jakarta.validation.constraints.Size;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.List;

/** The photos for the website. Everybody can load them. */
@RestController
public class ProductPhotoController {

    private final ProductCommandService productCommandService;

    public ProductPhotoController(ProductCommandService productCommandService) {
        this.productCommandService = productCommandService;
    }

    /** The ids of the photos that these products have now. A product without a photo is missing in the answer. */
    @GetMapping("/api/product-photos")
    public List<PhotoIdResponse> findPhotoIds(@RequestParam @Size(min = 1, max = 100) List<Long> productIds) {
        return productCommandService.getProductsWithPhoto(productIds).stream().map(PhotoIdResponse::from).toList();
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
