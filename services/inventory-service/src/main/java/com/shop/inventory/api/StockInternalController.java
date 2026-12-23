package com.shop.inventory.api;

import com.shop.inventory.application.StockService;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** For our other services only, not for browsers. order-service uses it to check stock. */
@RestController
public class StockInternalController {

    private final StockService stockService;

    public StockInternalController(StockService stockService) {
        this.stockService = stockService;
    }

    @GetMapping("/internal/stock")
    public List<StockResponse> getStock(@RequestParam @Size(min = 1, max = 100) List<Long> productIds) {
        return stockService.getStock(productIds).stream().map(StockResponse::from).toList();
    }
}
