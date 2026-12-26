package com.shop.identity.application;

import com.shop.identity.domain.BusinessRuleException;
import com.shop.identity.domain.EmailChangeToken;
import com.shop.identity.domain.Role;
import com.shop.identity.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class EmailChangeServiceTest {

    private final UserRepository users = mock(UserRepository.class);
    private final EmailChangeTokenRepository tokens = mock(EmailChangeTokenRepository.class);
    private final PasswordResetTokenRepository resetTokens = mock(PasswordResetTokenRepository.class);
    private final AccountService accounts = mock(AccountService.class);
    private final NotificationClient notifications = mock(NotificationClient.class);
    private final CustomerEventService events = mock(CustomerEventService.class);
    private final EmailChangeService service = new EmailChangeService(users, tokens, resetTokens, accounts, notifications, events,
            new IdentityProperties("issuer", Duration.ofMinutes(15), Duration.ofMinutes(2), Duration.ofDays(7), Duration.ofSeconds(10),
                    Duration.ofMinutes(30), "", Duration.ofMinutes(30), "http://shop/confirm", "", Duration.ofDays(90), "", "",
                    Map.of(), Map.of()));

    private final User ann = new User("ann@example.com", "hash", "Ann", Role.CUSTOMER);

    @BeforeEach
    void setUp() {
        when(accounts.findCustomer("ann")).thenReturn(ann);
    }

    @Test
    void sendsTheLinkToTheNewAddressButDoesNotChangeItYet() {
        service.sendLink("ann", "password", " New@Example.com ");

        ArgumentCaptor<String> link = ArgumentCaptor.forClass(String.class);
        verify(notifications).sendEmailChangeEmail(eq("new@example.com"), eq("Ann"), link.capture());
        assertTrue(link.getValue().startsWith("http://shop/confirm?token="));
        verify(accounts).checkPassword(ann, "password");
        verify(events).emailChangeRequested("ann");
        assertEquals("ann@example.com", ann.getEmail());
    }

    @Test
    void refusesTheSameAddressAUsedAddressAndASecondLink() {
        assertEquals("SAME_EMAIL", failWith("Ann@example.com"));

        when(users.existsByEmail("bob@example.com")).thenReturn(true);
        assertEquals("EMAIL_ALREADY_USED", failWith("bob@example.com"));

        when(tokens.existsByUserAndCreatedAtAfter(eq(ann), any())).thenReturn(true);
        assertEquals("EMAIL_JUST_SENT", failWith("new@example.com"));
        verifyNoInteractions(notifications, events);
    }

    @Test
    void theLinkChangesTheAddressAndEndsTheOldLinks() {
        store(ann, Instant.now().plusSeconds(60));

        service.confirm("ann", "secret");
        verify(events).customerChanged("ann"); // the search of the payments needs the new email

        assertEquals("new@example.com", ann.getEmail());
        verify(tokens).deleteByUser(ann);
        verify(resetTokens).deleteByUser(ann);
    }

    @Test
    void theLinkOfSomebodyElseOrAnOldLinkDoesNotWork() {
        store(new User("bob@example.com", "hash", "Bob", Role.CUSTOMER), Instant.now().plusSeconds(60));
        assertEquals("EMAIL_LINK_NOT_VALID", confirmError());

        store(ann, Instant.now().minusSeconds(1));
        assertEquals("EMAIL_LINK_NOT_VALID", confirmError());
        assertEquals("ann@example.com", ann.getEmail());
    }

    @Test
    void somebodyTookTheAddressBeforeTheLinkWasUsed() {
        store(ann, Instant.now().plusSeconds(60));
        when(users.existsByEmail("new@example.com")).thenReturn(true);

        assertEquals("EMAIL_ALREADY_USED", confirmError());
    }

    private void store(User user, Instant expiresAt) {
        when(tokens.findAndLock(SecretToken.hash("secret"))).thenReturn(
                Optional.of(new EmailChangeToken(user, "new@example.com", SecretToken.hash("secret"), expiresAt)));
    }

    private String failWith(String newEmail) {
        return assertThrows(BusinessRuleException.class, () -> service.sendLink("ann", "password", newEmail)).getCode();
    }

    private String confirmError() {
        return assertThrows(BusinessRuleException.class, () -> service.confirm("ann", "secret")).getCode();
    }
}
