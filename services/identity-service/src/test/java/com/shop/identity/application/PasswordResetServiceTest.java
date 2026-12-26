package com.shop.identity.application;

import com.shop.identity.domain.BusinessRuleException;
import com.shop.identity.domain.PasswordResetToken;
import com.shop.identity.domain.Role;
import com.shop.identity.domain.User;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PasswordResetServiceTest {

    private final UserRepository users = mock(UserRepository.class);
    private final PasswordResetTokenRepository tokens = mock(PasswordResetTokenRepository.class);
    private final NotificationClient notifications = mock(NotificationClient.class);
    private final AuthService authService = mock(AuthService.class);
    private final PasswordResetService service = new PasswordResetService(users, tokens, notifications, authService,
            new IdentityProperties("issuer", Duration.ofMinutes(15), Duration.ofMinutes(2), Duration.ofDays(7), Duration.ofSeconds(10),
                    Duration.ofMinutes(30), "http://shop/reset", Duration.ofMinutes(30), "", "", Duration.ofDays(90), "", "", Map.of(), Map.of()));

    private final User ann = new User("ann@example.com", "hash", "Ann", Role.CUSTOMER);

    @Test
    void sendsALinkToAKnownEmail() {
        when(users.findByEmail("ann@example.com")).thenReturn(Optional.of(ann));

        service.sendLink("Ann@example.com");

        verify(notifications).sendPasswordResetEmail(
                eq("ann@example.com"), eq("Ann"), startsWith("http://shop/reset?token="));
    }

    @Test
    void unknownEmailGetsNothing() {
        service.sendLink("bob@example.com");

        verify(notifications, never()).sendPasswordResetEmail(any(), any(), any());
    }

    @Test
    void validLinkChangesThePasswordOnce() {
        when(tokens.findAndLock(any())).thenReturn(Optional.of(tokenThatExpires(Instant.now().plusSeconds(60))));

        service.changePassword("token", "new-password");

        verify(authService).changePassword(ann, "new-password");
        verify(tokens).deleteByUser(ann);
    }

    @Test
    void oldLinkIsRefused() {
        when(tokens.findAndLock(any())).thenReturn(Optional.of(tokenThatExpires(Instant.now().minusSeconds(1))));

        assertThrows(BusinessRuleException.class, () -> service.changePassword("token", "new-password"));
        verify(authService, never()).changePassword(any(), any());
    }

    private PasswordResetToken tokenThatExpires(Instant expiresAt) {
        return new PasswordResetToken(ann, "hash", expiresAt);
    }
}
