package com.shop.order.application;

import com.shop.order.domain.BigCity;
import com.shop.order.domain.DeliveryWindow;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface DeliveryWindowRepository extends JpaRepository<DeliveryWindow, Long> {

    List<DeliveryWindow> findByCityOrderByStartHourAscEndHourAsc(BigCity city);

    List<DeliveryWindow> findAllByOrderByCityAscStartHourAscEndHourAscIdAsc();

    /** Two customers want the last place at the same moment: the second one waits here. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select w from DeliveryWindow w where w.id = :id")
    Optional<DeliveryWindow> findAndLock(Long id);
}
