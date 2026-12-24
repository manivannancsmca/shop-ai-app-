package com.shop.assistant.application;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SettingsServiceTest {

    private static final AssistantSettings ON = new AssistantSettings(true, true, true, true, 100_000);
    private static final AssistantSettings OFF = new AssistantSettings(false, true, true, true, 100_000);

    private final SettingsClient client = mock(SettingsClient.class);
    private final SettingsService service = new SettingsService(client);

    @Test
    void theSwitchWorksInBothDirections() {
        when(client.getSettings()).thenReturn(OFF);
        service.readAgain();
        assertThrows(AssistantOffException.class, service::checkIsOn);

        when(client.getSettings()).thenReturn(ON);
        service.readAgain();
        assertDoesNotThrow(service::checkIsOn);
    }

    @Test
    void withoutAnAnswerTheOldSettingsStay() {
        when(client.getSettings()).thenReturn(OFF).thenThrow(new IllegalStateException("no connection"));
        service.readAgain();
        service.readAgain();

        assertThrows(AssistantOffException.class, service::checkIsOn);
    }

    @Test
    void ifWeNeverGotTheSettingsWeDoNotAnswer() {
        when(client.getSettings()).thenThrow(new IllegalStateException("no connection"));
        service.readAgain();

        assertThrows(ServiceUnavailableException.class, service::checkIsOn);
    }
}
