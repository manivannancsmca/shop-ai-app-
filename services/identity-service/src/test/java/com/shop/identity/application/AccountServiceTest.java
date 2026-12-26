package com.shop.identity.application;

import com.shop.identity.domain.BusinessRuleException;
import com.shop.identity.domain.Role;
import com.shop.identity.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AccountServiceTest {

    private final UserRepository users = mock(UserRepository.class);
    private final RefreshTokenRepository refreshTokens = mock(RefreshTokenRepository.class);
    private final PasswordResetTokenRepository resetTokens = mock(PasswordResetTokenRepository.class);
    private final EmailChangeTokenRepository emailTokens = mock(EmailChangeTokenRepository.class);
    private final OrderClient orders = mock(OrderClient.class);
    private final CustomerEventService events = mock(CustomerEventService.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4); // 4 = fast, only for tests
    private final AuthService auth = mock(AuthService.class);
    private final AccountService service =
            new AccountService(users, refreshTokens, resetTokens, emailTokens, encoder, orders, events, auth);

    private final User ann = new User("ann@example.com", encoder.encode("correct-password"), "Ann", Role.CUSTOMER);

    @BeforeEach
    void setUp() {
        when(users.findByIdAndRole("ann", Role.CUSTOMER)).thenReturn(Optional.of(ann));
    }

    @Test
    void deletesTheAccountAndTellsTheOthers() {
        assertEquals(ann, service.delete("ann", "correct-password"));

        verify(refreshTokens).deleteByUser(ann);
        verify(resetTokens).deleteByUser(ann);
        verify(emailTokens).deleteByUser(ann);
        verify(users).delete(ann);
        verify(events).customerDeleted("ann");
    }

    @Test
    void aWrongPasswordDeletesNothing() {
        assertEquals("WRONG_PASSWORD", failWith("wrong-password").getCode());
        verifyNoInteractions(orders);
        nothingIsDeleted();
    }

    @Test
    void anOpenOrderDeletesNothing() {
        when(orders.countUnfinished("ann")).thenReturn(1L);

        assertEquals("ORDERS_NOT_FINISHED", failWith("correct-password").getCode());
        nothingIsDeleted();
    }

    @Test
    void aBlockedCustomerCannotDelete() {
        ann.block("Too many refunds");

        assertThrows(AccountBlockedException.class, () -> service.delete("ann", "correct-password"));
        nothingIsDeleted();
    }

    @Test
    void changesTheName() {
        service.changeName("ann", "  Ann Smith ");
        verify(events).customerChanged("ann");

        assertEquals("Ann Smith", ann.getFullName());
    }

    @Test
    void aNewPasswordEndsTheOldLinksAndStartsANewSession() {
        LoginResult newLogin = new LoginResult("access", "refresh");
        when(auth.startSession(ann)).thenReturn(newLogin);

        assertEquals(newLogin, service.changePassword("ann", "correct-password", "a-new-password"));
        verify(auth).changePassword(ann, "a-new-password");
        verify(resetTokens).deleteByUser(ann);
    }

    @Test
    void theOldPasswordMustBeRightAndTheNewOneDifferent() {
        assertEquals("WRONG_PASSWORD", assertThrows(BusinessRuleException.class,
                () -> service.changePassword("ann", "wrong-password", "a-new-password")).getCode());
        assertEquals("SAME_PASSWORD", assertThrows(BusinessRuleException.class,
                () -> service.changePassword("ann", "correct-password", "correct-password")).getCode());
        verifyNoInteractions(auth);
    }

    @Test
    void aBlockedCustomerCannotChangeAnything() {
        ann.block("Too many refunds");

        assertThrows(AccountBlockedException.class, () -> service.changeName("ann", "Bob"));
        assertThrows(AccountBlockedException.class,
                () -> service.changePassword("ann", "correct-password", "a-new-password"));
        verifyNoInteractions(auth);
    }

    private BusinessRuleException failWith(String password) {
        return assertThrows(BusinessRuleException.class, () -> service.delete("ann", password));
    }

    private void nothingIsDeleted() {
        verify(users, never()).delete(any(User.class));
        verifyNoInteractions(events);
    }
}
