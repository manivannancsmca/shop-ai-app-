package com.shop.productcommand.api;

import com.shop.productcommand.application.ProductCommandService;
import com.shop.productcommand.domain.Category;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * For our other services only, not for browsers.
 * order-service asks here for the price, because MySQL always has the newest one.
 * The copy in Elasticsearch can be a few seconds old.
 */
@RestController
public class InternalProductController {

    private final ProductCommandService productCommandService;

    public InternalProductController(ProductCommandService productCommandService) {
        this.productCommandService = productCommandService;
    }

    /** Returns only published products. A draft or retired product is missing from the answer. */
    @GetMapping("/internal/products")
    public List<InternalProductResponse> getPublished(@RequestParam @Size(min = 1, max = 100) List<Long> ids) {
        return productCommandService.getPublishedProducts(ids).stream().map(InternalProductResponse::from).toList();
    }

    /** order-service asks this before it saves a coupon for one category. */
    @GetMapping("/internal/categories")
    public List<String> getCategoryNames() {
        return productCommandService.listCategories().stream().map(Category::getName).toList();
    }
}
