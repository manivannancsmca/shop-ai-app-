package com.shop.governance.application;

import com.shop.events.AiUsageEvent;
import com.shop.governance.domain.AiSettings;
import com.shop.governance.domain.AiUsage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UsageServiceTest {

    private final AiUsageRepository repository = mock(AiUsageRepository.class);
    private final SettingsService settings = mock(SettingsService.class);
    private final UsageService service = new UsageService(repository, settings);

    @BeforeEach
    void prices() {
        when(settings.get()).thenReturn(
                new AiSettings(new BigDecimal("10"), new BigDecimal("300"), new BigDecimal("1500")));
    }

    @Test
    void savesTheCostAndTheDayInIndia() {
        service.save(event("2026-12-24T20:00:00Z")); // in India it is already 01:30 of the next day

        ArgumentCaptor<AiUsage> saved = ArgumentCaptor.forClass(AiUsage.class);
        verify(repository).save(saved.capture());
        assertEquals(LocalDate.of(2026, 12, 25), saved.getValue().getUsageDay());
        assertEquals(new BigDecimal("0.750000"), saved.getValue().getCost());
    }

    @Test
    void theSameEventCountsOnlyOnce() {
        when(repository.existsById("event-1")).thenReturn(true);

        service.save(event("2026-12-24T10:00:00Z"));

        verify(repository, never()).save(any());
    }

    private AiUsageEvent event(String time) {
        return new AiUsageEvent("event-1", "AiUsageRecorded", Instant.parse(time), "customer-1", "PRODUCTS",
                "llama3.2:3b", "products-v3", 2000L, 100L, 2, 8000L, true, false);
    }
}
