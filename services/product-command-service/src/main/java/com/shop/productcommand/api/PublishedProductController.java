package com.shop.productcommand.api;

import com.shop.productcommand.application.PublishedProductService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * For product-query-service, when Elasticsearch is down. The gateway has no route to it.
 * It needs no token, because everybody may see published products.
 */
@RestController
public class PublishedProductController {

    private final PublishedProductService publishedProductService;

    public PublishedProductController(PublishedProductService publishedProductService) {
        this.publishedProductService = publishedProductService;
    }

    @GetMapping("/api/published-products")
    public List<ProductResponse> find(@RequestParam(required = false) String q,
                                      @RequestParam(required = false) String category) {
        return publishedProductService.find(q, category).stream().map(ProductResponse::from).toList();
    }

    @GetMapping("/api/published-products/{id}")
    public ProductResponse get(@PathVariable Long id) {
        return ProductResponse.from(publishedProductService.get(id));
    }
}
