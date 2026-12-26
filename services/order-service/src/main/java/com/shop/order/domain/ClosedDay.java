package com.shop.order.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;

/** A day on which our team brings nothing, for example a public holiday. */
@Entity
@Table(name = "delivery_closed_days")
public class ClosedDay {

    @Id
    private LocalDate closedDay;

    protected ClosedDay() {
        // JPA needs an empty constructor
    }

    public ClosedDay(LocalDate closedDay) {
        this.closedDay = closedDay;
    }

    public LocalDate getClosedDay() {
        return closedDay;
    }
}
