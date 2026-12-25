package com.shop.order.application;

import com.shop.order.domain.SagaEvent;
import com.shop.order.domain.WaitingFor;

import java.time.Instant;
import java.util.List;

/**
 * waitingFor and waitingSince are null if the order waits for no other service.
 * stuck: it waits much too long, so somebody should look at it.
 */
public record SagaState(WaitingFor waitingFor, Instant waitingSince, boolean stuck, List<SagaEvent> events) {
}
