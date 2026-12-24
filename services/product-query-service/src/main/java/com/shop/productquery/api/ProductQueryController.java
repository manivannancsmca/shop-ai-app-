package com.shop.productquery.api;

import com.shop.productquery.application.ProductSearchResult;
import com.shop.productquery.application.ProductSearchService;
import com.shop.productquery.application.SortOption;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

/** Public API for customers. It has only GET methods. */
@RestController
public class ProductQueryController {

    private final ProductSearchService productSearchService;

    public ProductQueryController(ProductSearchService productSearchService) {
        this.productSearchService = productSearchService;
    }

    @GetMapping("/api/products/{id}")
    public ProductResponse getProduct(@PathVariable Long id) {
        return ProductResponse.from(productSearchService.getProduct(id));
    }

    // Elasticsearch returns only the first 10,000 results, so page * size must stay below that
    @GetMapping("/api/search/products")
    public SearchResponse search(@RequestParam(required = false) String q,
                                 @RequestParam(required = false) String category,
                                 @RequestParam(required = false) List<String> brand,
                                 @RequestParam(required = false) BigDecimal maxPrice,
                                 @RequestParam(defaultValue = "BEST_MATCH") SortOption sort,
                                 @RequestParam(defaultValue = "0") @Min(0) @Max(99) int page,
                                 @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        ProductSearchResult result =
                productSearchService.search(q, category, brand, maxPrice, sort, page, size);

        List<ProductResponse> products = result.hits().stream()
                .map(hit -> ProductResponse.from(hit.getContent()))
                .toList();
        return new SearchResponse(products, page, size, result.hits().getTotalHits(), result.onlySimilar());
    }

    /** Names for the search box, while the customer is typing. */
    @GetMapping("/api/search/suggestions")
    public List<String> suggest(@RequestParam @Size(max = 100) String q) {
        return productSearchService.suggest(q);
    }
}
