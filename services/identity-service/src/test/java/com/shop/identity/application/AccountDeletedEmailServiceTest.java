package com.shop.identity.application;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class AccountDeletedEmailServiceTest {

    private final NotificationClient notificationClient = mock(NotificationClient.class);
    private final AccountDeletedEmailService service = new AccountDeletedEmailService(notificationClient);

    @Test
    void sendsTheEmail() {
        service.send("ann@example.com", "Ann");

        verify(notificationClient).sendAccountDeletedEmail("ann@example.com", "Ann");
    }

    @Test
    void aProblemWithTheEmailIsNoProblemForTheCustomer() {
        doThrow(new IllegalStateException("no answer")).when(notificationClient)
                .sendAccountDeletedEmail("ann@example.com", "Ann");

        assertDoesNotThrow(() -> service.send("ann@example.com", "Ann"));
    }
}
