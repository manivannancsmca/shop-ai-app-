package com.shop.order.api;

import com.shop.order.application.BookedSlot;
import com.shop.order.application.DeliveryService;
import com.shop.order.domain.DeliverySlot;
import com.shop.order.domain.DeliveryWindow;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * When our own team brings orders in the big cities. SecurityConfig allows only users with the role ADMIN.
 * The lists have no pages, because there are only a few cities and times.
 */
@RestController
@RequestMapping("/api/admin/delivery-times")
public class AdminDeliveryController {

    private final DeliveryService deliveryService;

    public AdminDeliveryController(DeliveryService deliveryService) {
        this.deliveryService = deliveryService;
    }

    public record WindowList(List<DeliveryWindowResponse> windows) {
    }

    /** One window on one day. maxOrders can be lower than orders, if an admin changed it later. */
    public record Booked(Long windowId, LocalDate day, String city, String time, long orders, int maxOrders) {
    }

    public record BookedList(List<Booked> booked) {
    }

    /** orders: customers chose this day before the admin closed it. */
    public record Closed(LocalDate day, long orders) {
    }

    public record ClosedList(List<Closed> closedDays) {
    }

    @GetMapping
    public WindowList list() {
        return new WindowList(deliveryService.listWindows().stream().map(DeliveryWindowResponse::from).toList());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DeliveryWindowResponse create(@Valid @RequestBody CreateDeliveryWindowRequest request) {
        return DeliveryWindowResponse.from(deliveryService.create(request.city(), request.startHour(),
                request.endHour(), request.weekdays(), request.maxOrders()));
    }

    /** Orders that customers already placed stay, also if there are more of them now. */
    @PutMapping("/{id}")
    public DeliveryWindowResponse changeMaxOrders(@PathVariable Long id,
                                                  @Valid @RequestBody ChangeMaxOrdersRequest request) {
        return DeliveryWindowResponse.from(
                deliveryService.changeMaxOrders(id, request.version(), request.maxOrders()));
    }

    /** Customers cannot choose it from now on. We still bring the orders that have it. */
    @PostMapping("/{id}/stop")
    public DeliveryWindowResponse stop(@PathVariable Long id, @Valid @RequestBody VersionRequest request) {
        return DeliveryWindowResponse.from(deliveryService.stop(id, request.version()));
    }

    @PostMapping("/{id}/start")
    public DeliveryWindowResponse start(@PathVariable Long id, @Valid @RequestBody VersionRequest request) {
        return DeliveryWindowResponse.from(deliveryService.start(id, request.version()));
    }

    /** What we have to bring from today on. */
    @GetMapping("/booked")
    public BookedList listBooked() {
        Map<Long, DeliveryWindow> windows = deliveryService.listWindows().stream()
                .collect(Collectors.toMap(DeliveryWindow::getId, Function.identity()));
        return new BookedList(deliveryService.listBooked().stream().map(slot -> {
            DeliveryWindow window = windows.get(slot.windowId()); // never null: nobody can delete a window
            return new Booked(slot.windowId(), slot.day(), window.getCity().getTitle(),
                    DeliverySlot.hours(window.getStartHour(), window.getEndHour()), slot.orders(), window.getMaxOrders());
        }).toList());
    }

    @GetMapping("/closed-days")
    public ClosedList listClosedDays() {
        Map<LocalDate, Long> orders = deliveryService.listBooked().stream()
                .collect(Collectors.groupingBy(BookedSlot::day, Collectors.summingLong(BookedSlot::orders)));
        return new ClosedList(deliveryService.listClosedDays().stream()
                .map(day -> new Closed(day, orders.getOrDefault(day, 0L))).toList());
    }

    @PutMapping("/closed-days/{day}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void closeDay(@PathVariable LocalDate day) {
        deliveryService.closeDay(day);
    }

    @DeleteMapping("/closed-days/{day}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void openDay(@PathVariable LocalDate day) {
        deliveryService.openDay(day);
    }
}
