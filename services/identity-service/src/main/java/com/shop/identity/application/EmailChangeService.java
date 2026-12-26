package com.shop.identity.application;

import com.shop.identity.domain.BusinessRuleException;
import com.shop.identity.domain.EmailChangeToken;
import com.shop.identity.domain.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

/** A new email address: sends a link to it, and changes the address when the customer uses the link. */
@Service
public class EmailChangeService {

    private final UserRepository userRepository;
    private final EmailChangeTokenRepository emailChangeTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final AccountService accountService;
    private final NotificationClient notificationClient;
    private final CustomerEventService customerEventService;
    private final IdentityProperties properties;

    public EmailChangeService(UserRepository userRepository, EmailChangeTokenRepository emailChangeTokenRepository,
                              PasswordResetTokenRepository passwordResetTokenRepository, AccountService accountService,
                              NotificationClient notificationClient, CustomerEventService customerEventService,
                              IdentityProperties properties) {
        this.userRepository = userRepository;
        this.emailChangeTokenRepository = emailChangeTokenRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.accountService = accountService;
        this.notificationClient = notificationClient;
        this.customerEventService = customerEventService;
        this.properties = properties;
    }

    /**
     * The address does not change yet. First the customer must open the link, so we know that the address is right.
     * The event sends an email to the old address. So the customer notices it if somebody else did this.
     */
    @Transactional
    public void sendLink(String customerId, String password, String newEmail) {
        User customer = accountService.findCustomer(customerId);
        accountService.checkPassword(customer, password);
        String cleanEmail = AuthService.cleanEmail(newEmail);
        if (cleanEmail.equals(customer.getEmail())) {
            throw new BusinessRuleException("SAME_EMAIL", "This is already your email address.");
        }
        checkIsFree(cleanEmail);
        // At most one email per minute, so nobody can fill the mailbox of somebody else
        Instant oneMinuteAgo = Instant.now().minus(Duration.ofMinutes(1));
        if (emailChangeTokenRepository.existsByUserAndCreatedAtAfter(customer, oneMinuteAgo)) {
            throw new BusinessRuleException("EMAIL_JUST_SENT", "We just sent you a link. Please wait one minute.");
        }

        emailChangeTokenRepository.deleteByUser(customer); // only the newest link works
        String token = SecretToken.create();
        Instant expiresAt = Instant.now().plus(properties.emailChangeValidFor());
        emailChangeTokenRepository.save(
                new EmailChangeToken(customer, cleanEmail, SecretToken.hash(token), expiresAt));
        customerEventService.emailChangeRequested(customerId);

        // The last step. If the email cannot be sent, nothing is saved, and the customer can try again
        notificationClient.sendEmailChangeEmail(cleanEmail, customer.getFullName(),
                properties.emailChangePage() + "?token=" + token);
    }

    /**
     * The customer must be logged in here too. If the new address has a typing mistake, a stranger gets the link.
     * The link alone must not give the account to this person.
     */
    @Transactional
    public User confirm(String customerId, String token) {
        User customer = accountService.findCustomer(customerId);
        EmailChangeToken stored = emailChangeTokenRepository.findAndLock(SecretToken.hash(token))
                .filter(found -> !found.isExpired())
                .filter(found -> found.getUser().equals(customer))
                .orElseThrow(() -> new BusinessRuleException("EMAIL_LINK_NOT_VALID",
                        "This link is too old, was already used, or belongs to another account. Please ask for a new one."));
        checkIsFree(stored.getNewEmail()); // somebody could have registered with it since then

        customer.changeEmail(stored.getNewEmail());
        customerEventService.customerChanged(customerId);
        emailChangeTokenRepository.deleteByUser(customer);
        passwordResetTokenRepository.deleteByUser(customer); // these links are in the old mailbox
        return customer;
    }

    private void checkIsFree(String email) {
        if (userRepository.existsByEmail(email)) {
            throw new BusinessRuleException("EMAIL_ALREADY_USED", "An account with this email already exists.");
        }
    }
}
