package com.shop.productquery.api;

import com.shop.productquery.application.CataloguePage;
import com.shop.productquery.application.CatalogueService;
import com.shop.productquery.application.SearchFilter;
import com.shop.productquery.application.SortOption;
import com.shop.productquery.application.Suggestion;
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

    private final CatalogueService catalogueService;

    public ProductQueryController(CatalogueService catalogueService) {
        this.catalogueService = catalogueService;
    }

    @GetMapping("/api/products/{id}")
    public ProductResponse getProduct(@PathVariable Long id) {
        return ProductResponse.from(catalogueService.getProduct(id));
    }

    /** For the brand filter next to the results. */
    @GetMapping("/api/search/brands")
    public List<String> findBrands(@RequestParam(required = false) String q,
                                   @RequestParam(required = false) String category) {
        return catalogueService.findBrands(q, category);
    }

    // Elasticsearch returns only the first 10,000 results, so page * size must stay below that
    @GetMapping("/api/search/products")
    public SearchResponse search(@RequestParam(required = false) String q,
                                 @RequestParam(required = false) String category,
                                 @RequestParam(required = false) List<String> brand,
                                 @RequestParam(required = false) BigDecimal minPrice,
                                 @RequestParam(required = false) BigDecimal maxPrice,
                                 @RequestParam(defaultValue = "false") boolean onlyNew,
                                 @RequestParam(defaultValue = "BEST_MATCH") SortOption sort,
                                 @RequestParam(defaultValue = "0") @Min(0) @Max(99) int page,
                                 @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        SearchFilter filter = new SearchFilter(category, brand, minPrice, maxPrice, onlyNew);
        CataloguePage result = catalogueService.search(q, filter, sort, page, size);

        List<ProductResponse> products = result.products().stream().map(ProductResponse::from).toList();
        return new SearchResponse(products, page, size, result.total(), result.onlySimilar(), result.limited());
    }

    /** Product names, categories and brands for the search box, while the customer is typing. */
    @GetMapping("/api/search/suggestions")
    public List<Suggestion> suggest(@RequestParam @Size(max = 100) String q) {
        return catalogueService.suggest(q);
    }
}
