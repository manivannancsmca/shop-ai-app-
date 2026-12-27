package com.shop.inventory.application;

import com.shop.inventory.domain.AdjustmentReason;
import com.shop.inventory.domain.Reservation;
import com.shop.inventory.domain.ReservationStatus;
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

    /** With fewer items than this, the admin should order more. */
    private static final int LOW_STOCK = 5;

    private final StockItemRepository stockItemRepository;
    private final StockMovementRepository stockMovementRepository;
    private final ReservationRepository reservationRepository;

    public StockService(StockItemRepository stockItemRepository, StockMovementRepository stockMovementRepository,
                        ReservationRepository reservationRepository) {
        this.stockItemRepository = stockItemRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.reservationRepository = reservationRepository;
    }

    /** A product was published, changed or retired. Create its stock row, or update it. */
    @Transactional
    public void saveProduct(Long productId, String sku, String name, long productVersion, boolean sold) {
        List<StockItem> found = stockItemRepository.findAndLock(List.of(productId));
        StockItem stockItem = found.isEmpty()
                ? stockItemRepository.save(new StockItem(productId, sku, name, productVersion))
                : found.get(0);
        stockItem.update(name, productVersion, sold);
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

    /** For the text, see StockFilter. low = only products that are almost or completely sold out. unsold = only retired products. */
    public Page<StockItem> listStock(String text, boolean low, boolean unsold, ListOptions options, int page, int size) {
        Sort byName = Sort.by("name", "productId"); // the id, so two equal names never change their places
        Sort sort = options.toSort(byName, "productId", "name", "available", "reserved");
        return stockItemRepository.findAll(
                StockFilter.of(text, low ? LOW_STOCK : null, unsold), PageRequest.of(page, size, sort));
    }

    public List<StockItem> getStock(List<Long> productIds) {
        return stockItemRepository.findAllById(productIds);
    }

    /** The products that a customer can buy now. */
    public List<Long> findProductsInStock() {
        return stockItemRepository.findProductsInStock();
    }

    /** Which orders hold the reserved pieces of this product? Shipped and cancelled orders do not hold any more. */
    public List<Reservation> findOpenReservations(Long productId) {
        return reservationRepository.findTop50ByProductIdAndStatusInOrderById(
                productId, List.of(ReservationStatus.RESERVED, ReservationStatus.COMMITTED));
    }

    public List<StockMovement> recentMovements() {
        return stockMovementRepository.findTop20ByOrderByIdDesc();
    }
}
