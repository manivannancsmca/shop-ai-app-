package com.shop.order.api;

import com.shop.order.application.SagaState;
import com.shop.order.domain.SagaEvent;
import com.shop.order.domain.WaitingFor;

import java.time.Instant;
import java.util.List;

public record SagaResponse(WaitingFor waitingFor, Instant waitingSince, boolean stuck, List<Event> events) {

    public record Event(String service, String eventType, String note, Long returnId, Instant occurredAt,
                        Instant savedAt) {

        static Event from(SagaEvent event) {
            return new Event(event.getService(), event.getEventType(), event.getNote(), event.getReturnId(),
                    event.getOccurredAt(), event.getSavedAt());
        }
    }

    public static SagaResponse from(SagaState saga) {
        return new SagaResponse(saga.waitingFor(), saga.waitingSince(), saga.stuck(),
                saga.events().stream().map(Event::from).toList());
    }
}
