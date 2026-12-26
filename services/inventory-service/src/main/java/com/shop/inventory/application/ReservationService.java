package com.shop.inventory.application;

import com.shop.events.OrderEvent;
import com.shop.events.OrderEventItem;
import com.shop.inventory.domain.AdjustmentReason;
import com.shop.inventory.domain.ProcessedEvent;
import com.shop.inventory.domain.Reservation;
import com.shop.inventory.domain.ReservationStatus;
import com.shop.inventory.domain.StockItem;
import com.shop.inventory.domain.StockMovement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The inventory part of the order saga.
 * Each method is one transaction: the stock, the reservations, the answer event and
 * the "already handled" mark are saved together, or not at all.
 */
@Service
public class ReservationService {

    private static final Logger log = LoggerFactory.getLogger(ReservationService.class);

    private final StockItemRepository stockItemRepository;
    private final ReservationRepository reservationRepository;
    private final ProcessedEventRepository processedEventRepository;
    private final InventoryEventService inventoryEventService;
    private final StockMovementRepository stockMovementRepository;

    public ReservationService(StockItemRepository stockItemRepository,
                              ReservationRepository reservationRepository,
                              ProcessedEventRepository processedEventRepository,
                              InventoryEventService inventoryEventService,
                              StockMovementRepository stockMovementRepository) {
        this.stockItemRepository = stockItemRepository;
        this.reservationRepository = reservationRepository;
        this.processedEventRepository = processedEventRepository;
        this.inventoryEventService = inventoryEventService;
        this.stockMovementRepository = stockMovementRepository;
    }

    /** OrderPlaced: reserve every item of the order. If one item is missing, reserve nothing. */
    @Transactional
    public void reserveStock(OrderEvent order) {
        if (alreadyHandled(order)) {
            return;
        }
        if (processedEventRepository.existsById(cancelledMark(order))) {
            log.info("Order {}: already cancelled, so we reserve nothing", order.getOrderId());
            return;
        }

        List<Long> productIds = order.getItems().stream().map(OrderEventItem::getProductId).toList();
        Map<Long, StockItem> stock = findAndLock(productIds);

        // First check every item
        for (OrderEventItem item : order.getItems()) {
            StockItem stockItem = stock.get(item.getProductId());
            if (stockItem == null || !stockItem.hasEnough(item.getQuantity())) {
                String product = stockItem == null ? "product " + item.getProductId() : stockItem.getName();
                inventoryEventService.saveEvent("StockRejected", order, "Not enough stock for " + product + ".");
                log.info("Order {}: stock rejected, not enough of {}", order.getOrderId(), product);
                return;
            }
        }

        // Then reserve every item
        for (OrderEventItem item : order.getItems()) {
            stock.get(item.getProductId()).reserve(item.getQuantity());
            reservationRepository.save(new Reservation(order.getOrderId(), item.getProductId(), item.getQuantity()));
        }
        inventoryEventService.saveEvent("StockReserved", order, null);
        log.info("Order {}: stock reserved", order.getOrderId());
    }

    /** OrderConfirmed: the order is paid, so these items are really sold. */
    @Transactional
    public void commitStock(OrderEvent order) {
        if (alreadyHandled(order)) {
            return;
        }
        reservationRepository.findByOrderIdAndStatusIn(order.getOrderId(), List.of(ReservationStatus.RESERVED))
                .forEach(Reservation::markCommitted);
        log.info("Order {}: stock committed", order.getOrderId());
    }

    /**
     * OrderShipped: the items are gone, so they are no longer reserved. Normally they are COMMITTED. They are still
     * RESERVED if OrderConfirmed failed and comes later. Only a paid order can be shipped, so this is safe.
     */
    @Transactional
    public void shipStock(OrderEvent order) {
        if (alreadyHandled(order)) {
            return;
        }

        List<Reservation> reservations = reservationRepository.findByOrderIdAndStatusIn(
                order.getOrderId(), List.of(ReservationStatus.RESERVED, ReservationStatus.COMMITTED));
        Map<Long, StockItem> stock = findAndLock(reservations.stream().map(Reservation::getProductId).toList());
        for (Reservation reservation : reservations) {
            stock.get(reservation.getProductId()).ship(reservation.getQuantity());
            reservation.markShipped();
        }
        log.info("Order {}: stock shipped", order.getOrderId());
    }

    /** OrderCancelled: put the items back. This also works for a paid order that is not shipped yet. */
    @Transactional
    public void releaseStock(OrderEvent order) {
        if (alreadyHandled(order)) {
            return;
        }

        List<Reservation> reservations = reservationRepository.findByOrderIdAndStatusIn(
                order.getOrderId(), List.of(ReservationStatus.RESERVED, ReservationStatus.COMMITTED));
        if (reservations.isEmpty()) {
            // Nothing was reserved, for example because the stock was rejected. Or OrderPlaced failed, and an
            // admin sends it again later. Then we must know that nobody needs the items any more.
            processedEventRepository.save(new ProcessedEvent(cancelledMark(order)));
            return;
        }

        Map<Long, StockItem> stock = findAndLock(reservations.stream().map(Reservation::getProductId).toList());
        for (Reservation reservation : reservations) {
            stock.get(reservation.getProductId()).release(reservation.getQuantity());
            reservation.markReleased();
        }
        inventoryEventService.saveEvent("StockReleased", order, null);
        log.info("Order {}: stock released", order.getOrderId());
    }

    /** ReturnReceived: the customer sent a product back, so we can sell it again. Damaged pieces do not come into the stock. */
    @Transactional
    public void takeBackStock(OrderEvent event) {
        if (alreadyHandled(event)) {
            return;
        }
        Map<Long, StockItem> stock = findAndLock(event.getItems().stream().map(OrderEventItem::getProductId).toList());
        for (OrderEventItem item : event.getItems()) { // a return has only one item
            int goodPieces = item.getQuantity() - event.getDamagedQuantity();
            if (goodPieces <= 0) {
                log.info("Order {}: all returned pieces are damaged", event.getOrderId());
                continue;
            }
            StockItem stockItem = stock.get(item.getProductId());
            stockItem.adjust(goodPieces);
            // The admin sees it in the list of recent changes
            stockMovementRepository.save(
                    new StockMovement(stockItem, goodPieces, AdjustmentReason.CUSTOMER_RETURN));
            log.info("Order {}: {} returned pieces are back in stock", event.getOrderId(), goodPieces);
        }
    }

    /** A row in processed_event that says: this order was cancelled before we reserved anything. */
    private String cancelledMark(OrderEvent event) {
        return "cancelled-" + event.getOrderId();
    }

    private boolean alreadyHandled(OrderEvent event) {
        if (processedEventRepository.existsById(event.getEventId())) {
            log.info("Skipped {} for order {}, because it was already handled",
                    event.getEventType(), event.getOrderId());
            return true;
        }
        processedEventRepository.save(new ProcessedEvent(event.getEventId()));
        return false;
    }

    private Map<Long, StockItem> findAndLock(List<Long> productIds) {
        Map<Long, StockItem> stock = new HashMap<>();
        for (StockItem stockItem : stockItemRepository.findAndLock(productIds)) {
            stock.put(stockItem.getProductId(), stockItem);
        }
        return stock;
    }
}
