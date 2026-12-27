package com.shop.inventory.api;

import com.shop.inventory.application.ListOptions;
import com.shop.inventory.application.StockService;
import com.shop.inventory.domain.StockItem;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The admin stock screen. SecurityConfig allows only users with the role ADMIN. */
@RestController
@RequestMapping("/api/admin/stock")
public class StockAdminController {

    private final StockService stockService;

    public StockAdminController(StockService stockService) {
        this.stockService = stockService;
    }

    /** q = words from the name or SKU. A part of a word is enough. low = almost sold out, unsold = no longer sold. */
    @GetMapping
    public StockPageResponse list(@RequestParam(defaultValue = "") @Size(max = 200) String q,
                                  @RequestParam(defaultValue = "false") boolean low,
                                  @RequestParam(defaultValue = "false") boolean unsold,
                                  @ParameterObject ListOptions options,
                                  @RequestParam(defaultValue = "0") @Min(0) int page,
                                  @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        Page<StockItem> result = stockService.listStock(q, low, unsold, options, page, size);
        List<StockResponse> stock = result.getContent().stream().map(StockResponse::from).toList();
        return new StockPageResponse(stock, page, size, result.getTotalElements());
    }

    /** Stock for the products on one page of the admin product list. */
    @GetMapping("/products")
    public List<StockResponse> forProducts(@RequestParam @Size(min = 1, max = 100) List<Long> productIds) {
        return stockService.getStock(productIds).stream().map(StockResponse::from).toList();
    }

    @PostMapping("/{productId}/adjustments")
    public StockResponse adjust(@PathVariable Long productId, @Valid @RequestBody AdjustStockRequest request) {
        return StockResponse.from(stockService.adjust(productId, request.change(), request.reason()));
    }

    /** The orders that hold the reserved pieces of a product, at most the 50 oldest. */
    @GetMapping("/{productId}/reservations")
    public List<ReservationResponse> openReservations(@PathVariable Long productId) {
        return stockService.findOpenReservations(productId).stream().map(ReservationResponse::from).toList();
    }

    /** The last 20 changes made by admins, and by returned products. */
    @GetMapping("/movements")
    public List<StockMovementResponse> recentMovements() {
        return stockService.recentMovements().stream().map(StockMovementResponse::from).toList();
    }
}
