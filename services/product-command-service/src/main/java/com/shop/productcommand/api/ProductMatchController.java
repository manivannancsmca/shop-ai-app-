package com.shop.productcommand.api;

import com.shop.productcommand.application.ProductMatchService;
import com.shop.productcommand.domain.Product;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Products that go well together. The admin changes them, and everybody can read the ones that are for sale. */
@RestController
public class ProductMatchController {

    private final ProductMatchService matchService;

    public ProductMatchController(ProductMatchService matchService) {
        this.matchService = matchService;
    }

    @GetMapping("/api/product-matches")
    public List<ProductResponse> listForCustomers(@RequestParam Long productId) {
        return toResponses(matchService.getPublishedMatches(productId));
    }

    @GetMapping("/api/admin/products/{id}/matches")
    public List<ProductResponse> list(@PathVariable Long id) {
        return toResponses(matchService.getMatches(id));
    }

    /** PUT and not POST: the same call twice gives the same result. */
    @PutMapping("/api/admin/products/{id}/matches/{otherId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void connect(@PathVariable Long id, @PathVariable Long otherId) {
        matchService.connect(id, otherId);
    }

    @DeleteMapping("/api/admin/products/{id}/matches/{otherId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void disconnect(@PathVariable Long id, @PathVariable Long otherId) {
        matchService.disconnect(id, otherId);
    }

    private List<ProductResponse> toResponses(List<Product> products) {
        return products.stream().map(ProductResponse::from).toList();
    }
}
