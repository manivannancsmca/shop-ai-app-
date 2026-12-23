package com.shop.identity.application;

import com.shop.identity.domain.BusinessRuleException;
import com.shop.identity.domain.PasswordResetToken;
import com.shop.identity.domain.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

/** "Forgot password": sends a link by email, and changes the password when the link is used. */
@Service
public class PasswordResetService {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final NotificationClient notificationClient;
    private final AuthService authService;
    private final IdentityProperties properties;

    public PasswordResetService(UserRepository userRepository,
                                PasswordResetTokenRepository passwordResetTokenRepository,
                                NotificationClient notificationClient, AuthService authService,
                                IdentityProperties properties) {
        this.userRepository = userRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.notificationClient = notificationClient;
        this.authService = authService;
        this.properties = properties;
    }

    /**
     * @Async means: this runs in the background, and the caller gets the answer immediately.
     * So the answer is always the same and always fast, and nobody can find out
     * which emails have an account.
     */
    @Async
    public void sendLink(String email) {
        User user = userRepository.findByEmail(AuthService.cleanEmail(email)).orElse(null);
        if (user == null) {
            return;
        }
        // At most one email per minute, so nobody can fill the mailbox of somebody else
        Instant oneMinuteAgo = Instant.now().minus(Duration.ofMinutes(1));
        if (passwordResetTokenRepository.existsByUserAndCreatedAtAfter(user, oneMinuteAgo)) {
            return;
        }

        String token = SecretToken.create();
        Instant expiresAt = Instant.now().plus(properties.passwordResetValidFor());
        passwordResetTokenRepository.save(new PasswordResetToken(user, SecretToken.hash(token), expiresAt));

        String link = properties.passwordResetPage() + "?token=" + token;
        try {
            notificationClient.sendPasswordResetEmail(user.getEmail(), user.getFullName(), link);
        } catch (RuntimeException exception) {
            log.error("The password email for user {} was not sent", user.getId(), exception);
        }
    }

    @Transactional
    public void changePassword(String token, String newPassword) {
        PasswordResetToken stored = passwordResetTokenRepository.findAndLock(SecretToken.hash(token))
                .filter(found -> !found.isExpired())
                .orElseThrow(() -> new BusinessRuleException("RESET_LINK_NOT_VALID",
                        "This link is too old or was already used. Please ask for a new one."));

        authService.changePassword(stored.getUser(), newPassword);
        passwordResetTokenRepository.deleteByUser(stored.getUser()); // the link works only once
    }
}
