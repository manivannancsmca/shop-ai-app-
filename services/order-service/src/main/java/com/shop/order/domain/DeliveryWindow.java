package com.shop.order.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

/**
 * A time in which our team brings orders in one city, for example 10 am to 1 pm from Monday to Friday.
 * An admin can change only the number of orders, and stop it or start it again. For other hours, there is a new one.
 */
@Entity
@Table(name = "delivery_windows")
public class DeliveryWindow {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private BigCity city;

    private int startHour;
    private int endHour;
    private String weekdays; // "156": Monday, Friday and Saturday
    private int maxOrders;   // on each day
    private boolean active;

    @Version
    private Long version;

    protected DeliveryWindow() {
        // JPA needs an empty constructor
    }

    public DeliveryWindow(BigCity city, int startHour, int endHour, Collection<DayOfWeek> weekdays, int maxOrders) {
        if (startHour >= endHour) {
            throw new BusinessRuleException("DELIVERY_HOURS_WRONG", "The end must be later than the start.");
        }
        // The help document about the delivery says it too
        if (weekdays.contains(DayOfWeek.SUNDAY)) {
            throw new BusinessRuleException("NO_DELIVERY_ON_SUNDAYS", "We do not deliver on Sundays.");
        }
        this.city = city;
        this.startHour = startHour;
        this.endHour = endHour;
        this.weekdays = weekdays.stream().distinct().sorted()
                .map(day -> String.valueOf(day.getValue())).collect(Collectors.joining());
        this.maxOrders = maxOrders;
        this.active = true;
    }

    public boolean isOn(LocalDate day) {
        return getWeekdays().contains(day.getDayOfWeek());
    }

    /** The same hours on the same weekday would be twice in the list of the customer. */
    public boolean isSameTimeAs(DeliveryWindow other) {
        return city == other.city && startHour == other.startHour && endHour == other.endHour
                && getWeekdays().stream().anyMatch(other.getWeekdays()::contains);
    }

    public DeliverySlot on(LocalDate day) {
        return new DeliverySlot(id, day, startHour, endHour);
    }

    /** Orders that customers already placed stay, also if there are more of them now. */
    public void changeMaxOrders(int newMaxOrders) {
        this.maxOrders = newMaxOrders;
    }

    public void stop() {
        this.active = false;
    }

    public void start() {
        this.active = true;
    }

    public Long getId() {
        return id;
    }

    public BigCity getCity() {
        return city;
    }

    public int getStartHour() {
        return startHour;
    }

    public int getEndHour() {
        return endHour;
    }

    public List<DayOfWeek> getWeekdays() {
        return weekdays.chars().mapToObj(number -> DayOfWeek.of(number - '0')).toList();
    }

    public int getMaxOrders() {
        return maxOrders;
    }

    public boolean isActive() {
        return active;
    }

    public Long getVersion() {
        return version;
    }
}
