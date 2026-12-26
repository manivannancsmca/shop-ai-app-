package com.shop.notification.application;

import com.shop.notification.domain.Alert;
import com.shop.notification.domain.AlertKind;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AlertRepository extends JpaRepository<Alert, Long> {

    /** The problem that is there now. AlertService never saves two of the same kind. */
    Optional<Alert> findByKindAndEndedAtIsNull(AlertKind kind);

    boolean existsByKindAndOrderId(AlertKind kind, Long orderId);

    Optional<Alert> findByKindAndOrderId(AlertKind kind, Long orderId);

    Page<Alert> findByEndedAtIsNull(Pageable pageable);
}
