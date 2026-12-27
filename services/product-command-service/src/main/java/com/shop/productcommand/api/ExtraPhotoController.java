package com.shop.productcommand.api;

import com.shop.productcommand.application.ExtraPhotoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

/** More photos of a product. All lists have only the ids. ProductPhotoController sends the pictures. */
@RestController
public class ExtraPhotoController {

    private final ExtraPhotoService extraPhotoService;

    public ExtraPhotoController(ExtraPhotoService extraPhotoService) {
        this.extraPhotoService = extraPhotoService;
    }

    /** Everybody can call this. Without the main photo, because the customer already has its id. */
    @GetMapping("/api/product-photos/extra")
    public List<String> listForCustomers(@RequestParam Long productId) {
        return extraPhotoService.getPublishedPhotoIds(productId);
    }

    @GetMapping("/api/admin/products/{id}/extra-photos")
    public List<String> list(@PathVariable Long id) {
        return extraPhotoService.getPhotoIds(id);
    }

    @PostMapping(path = "/api/admin/products/{id}/extra-photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public PhotoIdResponse add(@PathVariable Long id, @RequestPart MultipartFile file) throws IOException {
        return new PhotoIdResponse(id, extraPhotoService.add(id, file.getBytes()));
    }

    @PutMapping("/api/admin/products/{id}/extra-photos")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changeOrder(@PathVariable Long id, @Valid @RequestBody ChangePhotoOrderRequest request) {
        extraPhotoService.changeOrder(id, request.photoIds());
    }

    @DeleteMapping("/api/admin/products/{id}/extra-photos/{photoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable Long id, @PathVariable String photoId) {
        extraPhotoService.remove(id, photoId);
    }
}
