package com.shop.inventory.application;

import com.shop.events.OrderEvent;
import com.shop.events.OrderEventItem;
import com.shop.inventory.domain.Reservation;
import com.shop.inventory.domain.ReservationStatus;
import com.shop.inventory.domain.StockItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReservationServiceTest {

    private final StockItemRepository stock = mock(StockItemRepository.class);
    private final ReservationRepository reservations = mock(ReservationRepository.class);
    private final ProcessedEventRepository processedEvents = mock(ProcessedEventRepository.class);
    private final InventoryEventService events = mock(InventoryEventService.class);
    private final StockMovementRepository movements = mock(StockMovementRepository.class);
    private final ReservationService service =
            new ReservationService(stock, reservations, processedEvents, events, movements);

    private final StockItem laptop = new StockItem(1L, "LAP-1042", "Arulon Book 14", 1);
    private final StockItem charger = new StockItem(2L, "CHG-2001", "Pebble 65 W charger", 1);

    @BeforeEach
    void setUp() {
        laptop.adjust(5);
        when(stock.findAndLock(any())).thenReturn(List.of(laptop, charger));
    }

    @Test
    void reservesEveryItem() {
        charger.adjust(5);
        OrderEvent order = orderPlaced();

        service.reserveStock(order);

        assertEquals(4, laptop.getAvailable());
        assertEquals(4, charger.getAvailable());
        verify(events).saveEvent("StockReserved", order, null);
    }

    @Test
    void reservesNothingWhenOneItemIsMissing() {
        OrderEvent order = orderPlaced(); // there is no charger in stock

        service.reserveStock(order);

        assertEquals(5, laptop.getAvailable());
        verify(events).saveEvent("StockRejected", order, "Not enough stock for Pebble 65 W charger.");
    }

    @Test
    void skipsAnEventThatWasAlreadyHandled() {
        charger.adjust(5);
        when(processedEvents.existsById("event-1")).thenReturn(true);

        service.reserveStock(orderPlaced());

        assertEquals(5, laptop.getAvailable());
        verify(events, never()).saveEvent(any(), any(), any());
    }

    @Test
    void anOrderThatWasCancelledBeforeReservesNothing() {
        charger.adjust(5);
        service.releaseStock(orderPlaced()); // OrderCancelled comes first, because OrderPlaced failed
        verify(processedEvents, times(2)).save(any()); // the event, and the mark for the order
        when(processedEvents.existsById("cancelled-10001")).thenReturn(true);

        service.reserveStock(orderPlaced());

        assertEquals(5, laptop.getAvailable());
        verify(events, never()).saveEvent(any(), any(), any());
    }

    @Test
    void putsPaidItemsBackWhenTheOrderIsCancelled() {
        laptop.reserve(1);
        Reservation paid = new Reservation(10001L, 1L, 1);
        paid.markCommitted();
        when(reservations.findByOrderIdAndStatusIn(any(), any())).thenReturn(List.of(paid));
        OrderEvent order = orderPlaced();

        service.releaseStock(order);

        assertEquals(5, laptop.getAvailable());
        assertEquals(ReservationStatus.RELEASED, paid.getStatus());
        verify(events).saveEvent("StockReleased", order, null);
    }

    @Test
    void shippedItemsAreNoLongerReserved() {
        laptop.reserve(1);
        Reservation paid = new Reservation(10001L, 1L, 1);
        paid.markCommitted();
        when(reservations.findByOrderIdAndStatusIn(any(), any())).thenReturn(List.of(paid));

        service.shipStock(orderPlaced());

        assertEquals(4, laptop.getAvailable());
        assertEquals(0, laptop.getReserved());
        assertEquals(ReservationStatus.SHIPPED, paid.getStatus());
    }

    @Test
    void returnedItemsCanBeSoldAgain() {
        service.takeBackStock(twoLaptopsReturned(0));

        assertEquals(7, laptop.getAvailable());
        assertEquals(0, laptop.getReserved());
        verify(movements).save(any());
    }

    @Test
    void damagedPiecesDoNotGoBackIntoTheStock() {
        service.takeBackStock(twoLaptopsReturned(1));

        assertEquals(6, laptop.getAvailable());
    }

    @Test
    void nothingChangesIfAllPiecesAreDamaged() {
        service.takeBackStock(twoLaptopsReturned(2));

        assertEquals(5, laptop.getAvailable());
        verify(movements, never()).save(any());
    }

    @Test
    void sameReturnTwiceChangesTheStockOnlyOnce() {
        when(processedEvents.existsById("event-1")).thenReturn(true);

        service.takeBackStock(orderPlaced());

        assertEquals(5, laptop.getAvailable());
    }

    private OrderEvent twoLaptopsReturned(int damaged) {
        return new OrderEvent("event-2", "ReturnReceived", Instant.now(), 10001L, "customer-1",
                new BigDecimal("115980.0000"), "INR", List.of(new OrderEventItem(1L, 2)), null, null, null, 5L, damaged, null);
    }

    private OrderEvent orderPlaced() {
        return new OrderEvent("event-1", "OrderPlaced", Instant.now(), 10001L, "customer-1",
                new BigDecimal("60189.0000"), "INR",
                List.of(new OrderEventItem(1L, 1), new OrderEventItem(2L, 1)), null, null, null, null, 0, null);
    }
}
