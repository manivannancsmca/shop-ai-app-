package com.shop.inventory.api;

import com.shop.inventory.application.StockService;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** For the website: shows "In stock" or "Only 3 left". Everybody can call it, without login. */
@RestController
public class PublicStockController {

    private final StockService stockService;

    public PublicStockController(StockService stockService) {
        this.stockService = stockService;
    }

    @GetMapping("/api/stock")
    public List<PublicStockResponse> getStock(@RequestParam @Size(min = 1, max = 100) List<Long> productIds) {
        return stockService.getStock(productIds).stream().map(PublicStockResponse::from).toList();
    }

    /** For the filter "In stock only" of the search: product-query-service asks for the ids. */
    @GetMapping("/api/stock/available-products")
    public List<Long> findProductsInStock() {
        return stockService.findProductsInStock();
    }
}
