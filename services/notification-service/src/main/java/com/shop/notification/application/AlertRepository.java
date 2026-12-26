package com.shop.notification.application;

import com.shop.notification.domain.Alert;
import com.shop.notification.domain.AlertKind;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface AlertRepository extends JpaRepository<Alert, Long>, JpaSpecificationExecutor<Alert> {

    /** The problem that is there now. AlertService never saves two of the same kind. */
    Optional<Alert> findByKindAndEndedAtIsNull(AlertKind kind);

    boolean existsByKindAndOrderId(AlertKind kind, Long orderId);

    Optional<Alert> findByKindAndOrderId(AlertKind kind, Long orderId);
}
