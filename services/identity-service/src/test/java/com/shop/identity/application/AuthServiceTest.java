package com.shop.identity.application;

import com.shop.identity.domain.RefreshToken;
import com.shop.identity.domain.Role;
import com.shop.identity.domain.User;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthServiceTest {

    private final UserRepository users = mock(UserRepository.class);
    private final RefreshTokenRepository refreshTokens = mock(RefreshTokenRepository.class);
    private final EmailChangeTokenRepository emailTokens = mock(EmailChangeTokenRepository.class);
    private final TokenService tokenService = mock(TokenService.class);
    private final CustomerEventService events = mock(CustomerEventService.class);
    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4); // 4 = fast, only for tests
    private final AuthService service = new AuthService(users, refreshTokens, emailTokens, encoder, tokenService,
            new IdentityProperties("issuer", Duration.ofMinutes(15), Duration.ofMinutes(2), Duration.ofDays(7), Duration.ofSeconds(10),
                    Duration.ofMinutes(30), "", Duration.ofMinutes(30), "", "", Duration.ofDays(90), "", "", Map.of(), Map.of()), events);

    private final User user =
            new User("ann@example.com", encoder.encode("correct-password"), "Ann", Role.CUSTOMER);

    @Test
    void aNewPasswordEndsAllLoginsAndTellsTheCustomer() {
        service.changePassword(user, "a-new-password");

        assertTrue(encoder.matches("a-new-password", user.getPasswordHash()));
        verify(refreshTokens).deleteByUser(user);
        verify(emailTokens).deleteByUser(user);
        verify(events).passwordChanged(user.getId());
    }

    @Test
    void newUserIsACustomerAndThePasswordIsHashed() {
        when(users.save(any())).thenAnswer(call -> call.getArgument(0));

        User created = service.register(" Ann@Example.com ", "correct-password", "Ann");

        assertEquals("ann@example.com", created.getEmail());
        assertEquals(Role.CUSTOMER, created.getRole());
        assertNotEquals("correct-password", created.getPasswordHash());
    }

    @Test
    void wrongPasswordAndUnknownEmailGiveTheSameMessage() {
        when(users.findByEmail("ann@example.com")).thenReturn(Optional.of(user));

        String wrongPassword = assertThrows(LoginFailedException.class,
                () -> service.login("ann@example.com", "wrong")).getMessage();
        String unknownEmail = assertThrows(LoginFailedException.class,
                () -> service.login("bob@example.com", "wrong")).getMessage();

        assertEquals(wrongPassword, unknownEmail);
    }

    @Test
    void blockedCustomerCannotLogIn() {
        when(users.findByEmail("ann@example.com")).thenReturn(Optional.of(user));
        user.block("Many unpaid orders");

        assertThrows(AccountBlockedException.class, () -> service.login("ann@example.com", "correct-password"));
        // With a wrong password, the answer does not show that the account is blocked
        assertThrows(LoginFailedException.class, () -> service.login("ann@example.com", "wrong"));

        user.unblock();
        service.login("ann@example.com", "correct-password");
    }

    @Test
    void blockedCustomerGetsNoNewToken() {
        RefreshToken stored = storedToken();
        user.block("Many unpaid orders");

        assertThrows(LoginFailedException.class, () -> service.refresh("old-token"));

        assertFalse(stored.isUsed());
        verify(refreshTokens).deleteSession("session-1");
    }

    @Test
    void refreshTokenIsReplaced() {
        RefreshToken stored = storedToken();

        LoginResult result = service.refresh("old-token");

        assertTrue(stored.isUsed());
        assertNotEquals("old-token", result.refreshToken());
    }

    @Test
    void reloadingThePageTwiceKeepsTheLogin() {
        storedToken();
        LoginResult first = service.refresh("old-token");

        LoginResult second = service.refresh("old-token");

        assertNotEquals(first.refreshToken(), second.refreshToken());
        verify(refreshTokens, never()).deleteSession(any());
    }

    @Test
    void usingATokenAgainDoesNotMakeTheGraceTimeLonger() {
        RefreshToken stored = storedToken();
        service.refresh("old-token");
        setUsedAt(stored, Instant.now().minusSeconds(8));
        service.refresh("old-token");

        assertTrue(stored.wasUsedWithin(Duration.ofSeconds(10)));
        assertFalse(stored.wasUsedWithin(Duration.ofSeconds(5)));
    }

    @Test
    void blockedCustomerGetsNoNewTokenInTheGraceTime() {
        storedToken();
        service.refresh("old-token");
        user.block("Many unpaid orders");

        assertThrows(LoginFailedException.class, () -> service.refresh("old-token"));
        verify(refreshTokens).deleteSession("session-1");
    }

    /** Tokens that were used before we saved the time. */
    @Test
    void usedTokenWithoutATimeEndsTheSession() {
        RefreshToken stored = storedToken();
        service.refresh("old-token");
        setUsedAt(stored, null);

        assertThrows(LoginFailedException.class, () -> service.refresh("old-token"));
        verify(refreshTokens).deleteSession("session-1");
    }

    @Test
    void usingATokenAgainLaterEndsTheSession() {
        RefreshToken stored = storedToken();
        service.refresh("old-token");
        setUsedAt(stored, Instant.now().minusSeconds(11));

        assertThrows(LoginFailedException.class, () -> service.refresh("old-token"));
        verify(refreshTokens).deleteSession("session-1");
    }

    private static void setUsedAt(RefreshToken token, Instant time) {
        ReflectionTestUtils.setField(token, "usedAt", time);
    }

    private RefreshToken storedToken() {
        RefreshToken stored = new RefreshToken(user, "session-1", "hash", Instant.now().plusSeconds(60));
        when(refreshTokens.findAndLock(any())).thenReturn(Optional.of(stored));
        return stored;
    }
}
