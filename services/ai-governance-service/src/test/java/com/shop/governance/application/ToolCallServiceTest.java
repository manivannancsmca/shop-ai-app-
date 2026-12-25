package com.shop.governance.application;

import com.shop.events.ToolCalledEvent;
import com.shop.governance.domain.ToolCall;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ToolCallServiceTest {

    private final ToolCallRepository calls = mock(ToolCallRepository.class);
    private final ToolCallService service = new ToolCallService(calls);

    @Test
    void theSameEventIsSavedOnlyOnce() {
        when(calls.existsById("call-1")).thenReturn(true);

        service.save(event("find_products"));

        verify(calls, never()).save(any());
    }

    @Test
    void aVeryLongInventedNameDoesNotBreakTheTable() {
        service.save(event("x".repeat(5000)));

        ArgumentCaptor<ToolCall> saved = ArgumentCaptor.forClass(ToolCall.class);
        verify(calls).save(saved.capture());
        assertEquals(100, saved.getValue().getTool().length());
    }

    private ToolCalledEvent event(String tool) {
        return ToolCalledEvent.newBuilder().setEventId("call-1").setEventType("ToolCalled").setOccurredAt(Instant.now())
                .setCustomerId("customer-1").setTool(tool).setResult("DENIED").setArgumentHash("").setDurationMs(0)
                .setTraceId("").build();
    }
}
