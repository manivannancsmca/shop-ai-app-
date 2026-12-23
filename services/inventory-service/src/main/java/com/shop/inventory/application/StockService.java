package com.shop.inventory.application;

import com.shop.inventory.domain.AdjustmentReason;
import com.shop.inventory.domain.StockItem;
import com.shop.inventory.domain.StockMovement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Reads stock, and lets an admin change it. */
@Service
public class StockService {

    private final StockItemRepository stockItemRepository;
    private final StockMovementRepository stockMovementRepository;

    public StockService(StockItemRepository stockItemRepository, StockMovementRepository stockMovementRepository) {
        this.stockItemRepository = stockItemRepository;
        this.stockMovementRepository = stockMovementRepository;
    }

    /** A product was published or changed. Create its stock row, or update the name. */
    @Transactional
    public void saveProduct(Long productId, String sku, String name) {
        List<StockItem> found = stockItemRepository.findAndLock(List.of(productId));
        if (found.isEmpty()) {
            stockItemRepository.save(new StockItem(productId, sku, name));
        } else {
            found.get(0).rename(name);
        }
    }

    @Transactional
    public StockItem adjust(Long productId, int change, AdjustmentReason reason) {
        List<StockItem> found = stockItemRepository.findAndLock(List.of(productId));
        if (found.isEmpty()) {
            throw new NotFoundException("Product " + productId + " was not found.");
        }
        StockItem stockItem = found.get(0);
        stockItem.adjust(change);
        stockMovementRepository.save(new StockMovement(stockItem, change, reason));
        return stockItem;
    }

    public Page<StockItem> listStock(int page, int size) {
        return stockItemRepository.findAll(PageRequest.of(page, size, Sort.by("name")));
    }

    public List<StockItem> getStock(List<Long> productIds) {
        return stockItemRepository.findAllById(productIds);
    }

    public List<StockMovement> recentMovements() {
        return stockMovementRepository.findTop20ByOrderByIdDesc();
    }
}
