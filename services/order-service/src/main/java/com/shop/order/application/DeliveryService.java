package com.shop.order.application;

import com.shop.order.domain.BigCity;
import com.shop.order.domain.BusinessRuleException;
import com.shop.order.domain.ClosedDay;
import com.shop.order.domain.DeliverySlot;
import com.shop.order.domain.DeliveryWindow;
import com.shop.order.domain.OrderStatus;
import com.shop.order.domain.ShopTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** The delivery times in the big cities: customers choose one, and admins create and stop them. */
@Service
public class DeliveryService {

    /** Until this hour, a customer can still choose tomorrow. After it, our team has no time to pack the order. */
    private static final int LAST_HOUR_FOR_TOMORROW = 18;
    private static final int DAYS_AHEAD = 7;

    /** A cancelled order gives its place back. */
    static final List<OrderStatus> CANCELLED =
            List.of(OrderStatus.CANCELLED, OrderStatus.REFUND_PENDING, OrderStatus.REFUNDED);

    private final DeliveryWindowRepository windowRepository;
    private final ClosedDayRepository closedDayRepository;
    private final OrderRepository orderRepository;

    public DeliveryService(DeliveryWindowRepository windowRepository, ClosedDayRepository closedDayRepository,
                           OrderRepository orderRepository) {
        this.windowRepository = windowRepository;
        this.closedDayRepository = closedDayRepository;
        this.orderRepository = orderRepository;
    }

    /** Full times are in the list too, so the customer sees why a time cannot be chosen. */
    @Transactional(readOnly = true)
    public FreeSlots findSlots(String pinCode, LocalDateTime now) {
        BigCity city = BigCity.find(pinCode).orElse(null);
        if (city == null) {
            return new FreeSlots(null, List.of());
        }
        List<DeliveryWindow> windows = windowRepository.findByCityOrderByStartHourAscEndHourAsc(city);
        List<BookedSlot> booked = orderRepository.countDeliveriesFrom(now.toLocalDate(), CANCELLED);
        List<FreeSlots.Slot> slots = new ArrayList<>();
        for (LocalDate day : findOpenDays(now)) {
            for (DeliveryWindow window : windows) {
                if (window.isActive() && window.isOn(day)) {
                    boolean full = countOrders(booked, window.getId(), day) >= window.getMaxOrders();
                    slots.add(new FreeSlots.Slot(window.on(day), full));
                }
            }
        }
        return new FreeSlots(city, slots);
    }

    /** Throws an exception with a clear text if we cannot bring an order to this PIN code at this time. */
    @Transactional(readOnly = true)
    public DeliverySlot check(Long windowId, LocalDate day, String pinCode, LocalDateTime now) {
        DeliveryWindow window = windowRepository.findById(windowId).orElse(null);
        if (window == null || !window.isActive() || !window.isOn(day) || !findOpenDays(now).contains(day)
                || BigCity.find(pinCode).orElse(null) != window.getCity()) {
            throw new BusinessRuleException("DELIVERY_TIME_NOT_POSSIBLE",
                    "We cannot bring your order at this time. Please choose another delivery time.");
        }
        if (orderRepository.countByDeliveryWindowIdAndDeliveryDayAndStatusNotIn(windowId, day, CANCELLED)
                >= window.getMaxOrders()) {
            throw new BusinessRuleException("DELIVERY_TIME_FULL",
                    "This delivery time is full now. Please choose another one.");
        }
        return window.on(day);
    }

    private List<LocalDate> findOpenDays(LocalDateTime now) {
        LocalDate today = now.toLocalDate();
        LocalDate lastDay = today.plusDays(DAYS_AHEAD);
        Set<LocalDate> closed = Set.copyOf(closedDayRepository.findByClosedDayGreaterThanEqualOrderByClosedDay(today)
                .stream().map(ClosedDay::getClosedDay).toList());
        List<LocalDate> days = new ArrayList<>();
        LocalDate firstDay = today.plusDays(now.getHour() < LAST_HOUR_FOR_TOMORROW ? 1 : 2);
        for (LocalDate day = firstDay; !day.isAfter(lastDay); day = day.plusDays(1)) {
            if (day.getDayOfWeek() != DayOfWeek.SUNDAY && !closed.contains(day)) {
                days.add(day);
            }
        }
        return days;
    }

    private static long countOrders(List<BookedSlot> booked, Long windowId, LocalDate day) {
        return booked.stream().filter(slot -> slot.windowId().equals(windowId) && slot.day().equals(day))
                .mapToLong(BookedSlot::orders).sum();
    }

    @Transactional(readOnly = true)
    public List<DeliveryWindow> listWindows() {
        return windowRepository.findAllByOrderByCityAscStartHourAscEndHourAscIdAsc();
    }

    /** From today on. Also orders of a window that an admin has stopped, because we still bring them. */
    @Transactional(readOnly = true)
    public List<BookedSlot> listBooked() {
        return orderRepository.countDeliveriesFrom(ShopTime.today(), CANCELLED);
    }

    @Transactional
    public DeliveryWindow create(BigCity city, int startHour, int endHour, List<DayOfWeek> weekdays, int maxOrders) {
        DeliveryWindow window = new DeliveryWindow(city, startHour, endHour, weekdays, maxOrders);
        if (windowRepository.findByCityOrderByStartHourAscEndHourAsc(city).stream().anyMatch(window::isSameTimeAs)) {
            throw new BusinessRuleException("DELIVERY_TIME_ALREADY_EXISTS", "There is already this time in "
                    + city.getTitle() + " on one of these weekdays. Change that one, or start it again.");
        }
        return windowRepository.save(window);
    }

    @Transactional
    public DeliveryWindow changeMaxOrders(Long id, Long version, int maxOrders) {
        DeliveryWindow window = findForChange(id, version);
        window.changeMaxOrders(maxOrders);
        return windowRepository.saveAndFlush(window); // flush now, so the answer has the new version
    }

    @Transactional
    public DeliveryWindow stop(Long id, Long version) {
        DeliveryWindow window = findForChange(id, version);
        window.stop();
        return windowRepository.saveAndFlush(window);
    }

    @Transactional
    public DeliveryWindow start(Long id, Long version) {
        DeliveryWindow window = findForChange(id, version);
        window.start();
        return windowRepository.saveAndFlush(window);
    }

    private DeliveryWindow findForChange(Long id, Long version) {
        DeliveryWindow window = windowRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Delivery time " + id + " was not found."));
        if (!window.getVersion().equals(version)) {
            throw new BusinessRuleException("STALE_VERSION",
                    "This delivery time was just changed. Please read it again.");
        }
        return window;
    }

    @Transactional(readOnly = true)
    public List<LocalDate> listClosedDays() {
        return closedDayRepository.findByClosedDayGreaterThanEqualOrderByClosedDay(ShopTime.today()).stream()
                .map(ClosedDay::getClosedDay).toList();
    }

    /** Orders that customers already placed for this day stay. The admin sees their number. */
    @Transactional
    public void closeDay(LocalDate day) {
        closedDayRepository.save(new ClosedDay(day)); // a second click changes nothing
    }

    @Transactional
    public void openDay(LocalDate day) {
        closedDayRepository.deleteById(day); // nothing happens if another admin was faster
    }
}
