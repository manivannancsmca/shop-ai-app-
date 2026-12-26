package com.shop.order.application;

import com.shop.order.domain.BigCity;
import com.shop.order.domain.BusinessRuleException;
import com.shop.order.domain.ClosedDay;
import com.shop.order.domain.DeliveryWindow;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

class DeliveryServiceTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 28);
    private static final LocalDate TUESDAY = MONDAY.plusDays(1);
    private static final LocalDate SUNDAY = MONDAY.plusDays(6);
    private static final LocalDateTime MONDAY_NOON = MONDAY.atTime(12, 0);
    private static final List<DayOfWeek> ALL_WEEK = List.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY);

    private final DeliveryWindowRepository windows = mock(DeliveryWindowRepository.class);
    private final ClosedDayRepository closedDays = mock(ClosedDayRepository.class);
    private final OrderRepository orders = mock(OrderRepository.class);
    private final DeliveryService service = new DeliveryService(windows, closedDays, orders);

    private final DeliveryWindow window = spy(new DeliveryWindow(BigCity.CHENNAI, 10, 13, ALL_WEEK, 2));

    @BeforeEach
    void oneWindowInChennaiForTwoOrders() {
        when(window.getId()).thenReturn(1L);
        when(windows.findById(1L)).thenReturn(Optional.of(window));
        when(windows.findByCityOrderByStartHourAscEndHourAsc(BigCity.CHENNAI)).thenReturn(List.of(window));
    }

    @Test
    void theCustomerCanChooseTheNextSevenDaysWithoutSunday() {
        assertEquals(List.of(TUESDAY, MONDAY.plusDays(2), MONDAY.plusDays(3), MONDAY.plusDays(4),
                MONDAY.plusDays(5), MONDAY.plusDays(7)), findDays(MONDAY_NOON));
    }

    @Test
    void afterSixInTheEveningTomorrowIsTooSoon() {
        assertEquals(TUESDAY, findDays(MONDAY.atTime(17, 59)).getFirst());
        assertEquals(TUESDAY.plusDays(1), findDays(MONDAY.atTime(18, 0)).getFirst());
        assertEquals("DELIVERY_TIME_NOT_POSSIBLE", codeFor(TUESDAY, "600001", MONDAY.atTime(18, 0)));
    }

    @Test
    void aClosedDayIsNotInTheList() {
        when(closedDays.findByClosedDayGreaterThanEqualOrderByClosedDay(MONDAY)).thenReturn(List.of(new ClosedDay(TUESDAY)));

        assertEquals(TUESDAY.plusDays(1), findDays(MONDAY_NOON).getFirst());
        assertEquals("DELIVERY_TIME_NOT_POSSIBLE", codeFor(TUESDAY, "600001", MONDAY_NOON));
    }

    @Test
    void outsideTheBigCitiesThereIsNothingToChoose() {
        FreeSlots found = service.findSlots("625001", MONDAY_NOON);

        assertNull(found.city());
        assertEquals(List.of(), found.slots());
        assertEquals("DELIVERY_TIME_NOT_POSSIBLE", codeFor(TUESDAY, "625001", MONDAY_NOON));
    }

    @Test
    void aTimeOfAnotherCityIsNotPossible() {
        assertEquals("DELIVERY_TIME_NOT_POSSIBLE", codeFor(TUESDAY, "110001", MONDAY_NOON));
    }

    @Test
    void sundaysTheDayOfTodayAndDaysTooFarAwayAreNotPossible() {
        for (LocalDate day : List.of(SUNDAY, MONDAY, MONDAY.minusDays(1), MONDAY.plusDays(8))) {
            assertEquals("DELIVERY_TIME_NOT_POSSIBLE", codeFor(day, "600001", MONDAY_NOON));
        }
    }

    @Test
    void aStoppedTimeIsNotPossible() {
        window.stop();

        assertEquals(List.of(), service.findSlots("600001", MONDAY_NOON).slots());
        assertEquals("DELIVERY_TIME_NOT_POSSIBLE", codeFor(TUESDAY, "600001", MONDAY_NOON));
    }

    @Test
    void aFullTimeIsInTheListButNobodyCanTakeIt() {
        when(orders.countDeliveriesFrom(eq(MONDAY), any())).thenReturn(List.of(
                new BookedSlot(1L, TUESDAY, 2), new BookedSlot(1L, TUESDAY.plusDays(1), 1)));
        when(orders.countByDeliveryWindowIdAndDeliveryDayAndStatusNotIn(eq(1L), eq(TUESDAY), any())).thenReturn(2L);
        when(orders.countByDeliveryWindowIdAndDeliveryDayAndStatusNotIn(eq(1L), eq(TUESDAY.plusDays(1)), any())).thenReturn(1L);

        List<FreeSlots.Slot> slots = service.findSlots("600001", MONDAY_NOON).slots();

        assertEquals(List.of(true, false), slots.stream().limit(2).map(FreeSlots.Slot::full).toList());
        assertEquals("DELIVERY_TIME_FULL", codeFor(TUESDAY, "600001", MONDAY_NOON));
        assertEquals(TUESDAY.plusDays(1), service.check(1L, TUESDAY.plusDays(1), "600001", MONDAY_NOON).day());
    }

    @Test
    void theSameTimeCannotBeCreatedTwice() {
        BusinessRuleException error = assertThrows(BusinessRuleException.class,
                () -> service.create(BigCity.CHENNAI, 10, 13, List.of(DayOfWeek.MONDAY), 5));

        assertEquals("DELIVERY_TIME_ALREADY_EXISTS", error.getCode());
    }

    private List<LocalDate> findDays(LocalDateTime now) {
        return service.findSlots("600001", now).slots().stream().map(slot -> slot.slot().day()).toList();
    }

    private String codeFor(LocalDate day, String pinCode, LocalDateTime now) {
        return assertThrows(BusinessRuleException.class, () -> service.check(1L, day, pinCode, now)).getCode();
    }
}
