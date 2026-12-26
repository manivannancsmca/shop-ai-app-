package com.shop.order.application;

import com.shop.order.domain.ClosedDay;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface ClosedDayRepository extends JpaRepository<ClosedDay, LocalDate> {

    List<ClosedDay> findByClosedDayGreaterThanEqualOrderByClosedDay(LocalDate firstDay);
}
