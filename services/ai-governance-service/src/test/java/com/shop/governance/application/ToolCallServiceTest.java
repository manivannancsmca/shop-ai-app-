package com.shop.governance.application;

import com.shop.events.ToolCalledEvent;
import com.shop.governance.domain.ToolCall;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ToolCallServiceTest {

    private final ToolCallRepository calls = mock(ToolCallRepository.class);
    private final SafetyFinder finder = mock(SafetyFinder.class);
    private final ToolCallService service = new ToolCallService(calls, finder);

    @Test
    void theSameEventIsSavedOnlyOnce() {
        when(calls.existsById("call-1")).thenReturn(true);

        service.save(event("find_products"));

        verify(calls, never()).saveAndFlush(any());
    }

    @Test
    void aVeryLongInventedNameDoesNotBreakTheTable() {
        when(calls.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));

        service.save(event("x".repeat(5000)));

        ArgumentCaptor<ToolCall> saved = ArgumentCaptor.forClass(ToolCall.class);
        verify(calls).saveAndFlush(saved.capture());
        verify(finder).addToolCall("call-1", saved.getValue().getSearchText()); // so the search finds it
        assertEquals(100, saved.getValue().getTool().length());
    }

    @Test
    void theListKeepsTheOrderOfTheSearch() {
        ToolCall first = call("call-1");
        ToolCall second = call("call-2");
        when(finder.findToolCalls("orders", null, null, ListOptions.NONE, 0, 20))
                .thenReturn(new Found<>(List.of("call-2", "call-1"), 0, 20, 2, false));
        when(calls.findAllById(List.of("call-2", "call-1"))).thenReturn(List.of(first, second));

        assertEquals(List.of(second, first), service.list("orders", null, null, ListOptions.NONE, 0, 20).rows());
    }

    private ToolCall call(String id) {
        ToolCall call = new ToolCall(event("get_my_orders"));
        ReflectionTestUtils.setField(call, "eventId", id);
        return call;
    }

    private ToolCalledEvent event(String tool) {
        return ToolCalledEvent.newBuilder().setEventId("call-1").setEventType("ToolCalled").setOccurredAt(Instant.now())
                .setCustomerId("customer-1").setTool(tool).setResult("DENIED").setArgumentHash("").setDurationMs(0)
                .setTraceId("").build();
    }
}
