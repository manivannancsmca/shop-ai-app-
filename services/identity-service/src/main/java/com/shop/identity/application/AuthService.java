package com.shop.identity.application;

import com.shop.identity.domain.BusinessRuleException;
import com.shop.identity.domain.RefreshToken;
import com.shop.identity.domain.Role;
import com.shop.identity.domain.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

/** Register, log in, stay logged in and log out. */
@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final EmailChangeTokenRepository emailChangeTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final IdentityProperties properties;
    private final CustomerEventService customerEventService;
    private final String hashForUnknownUser;

    public AuthService(UserRepository userRepository, RefreshTokenRepository refreshTokenRepository,
                       EmailChangeTokenRepository emailChangeTokenRepository, PasswordEncoder passwordEncoder,
                       TokenService tokenService, IdentityProperties properties,
                       CustomerEventService customerEventService) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.emailChangeTokenRepository = emailChangeTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.properties = properties;
        this.customerEventService = customerEventService;
        this.hashForUnknownUser = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    /** Everybody who registers is a customer. Nobody can make themselves an admin. */
    @Transactional
    public User register(String email, String password, String fullName) {
        String cleanEmail = cleanEmail(email);
        if (userRepository.existsByEmail(cleanEmail)) {
            throw new BusinessRuleException("EMAIL_ALREADY_USED", "An account with this email already exists.");
        }
        return userRepository.save(new User(cleanEmail, hashPassword(password), fullName, Role.CUSTOMER));
    }

    @Transactional
    public LoginResult login(String email, String password) {
        User user = userRepository.findByEmail(cleanEmail(email)).orElse(null);

        // Always check a hash, also for an unknown email. Otherwise the answer would be faster,
        // and an attacker could find out which emails have an account.
        String hash = user == null ? hashForUnknownUser : user.getPasswordHash();
        boolean passwordIsRight = passwordEncoder.matches(password, hash);
        if (user == null || !passwordIsRight) {
            throw new LoginFailedException("The email or password is wrong.");
        }
        // Only after the password check. Otherwise everybody could find out who is blocked
        if (user.isBlocked()) {
            throw new AccountBlockedException();
        }
        return startSession(user);
    }

    /** The caller must check first who it is. */
    @Transactional
    public LoginResult startSession(User user) {
        return createTokens(user, UUID.randomUUID().toString());
    }

    /**
     * Exchanges a refresh token for new tokens.
     * If a token is used a second time, somebody may have stolen it. Then we end the session,
     * and both the thief and the customer must log in again.
     */
    // noRollbackFor: the deleted session must stay deleted, although we throw an exception
    @Transactional(noRollbackFor = LoginFailedException.class)
    public LoginResult refresh(String refreshToken) {
        RefreshToken stored = refreshTokenRepository.findAndLock(SecretToken.hash(refreshToken))
                .orElseThrow(() -> new LoginFailedException("Please log in again."));
        // A customer who reloads the page twice stops the first refresh, and the browser never gets the new token.
        // So it sends the old one again. For a few seconds this is fine, later it was probably stolen.
        if (stored.isUsed() && !stored.wasUsedWithin(properties.refreshTokenGraceTime())) {
            log.warn("ALERT: a used refresh token came back for user {}. Session ended", stored.getUser().getId());
            refreshTokenRepository.deleteSession(stored.getSessionId());
            throw new LoginFailedException("Please log in again.");
        }
        if (stored.isExpired()) {
            throw new LoginFailedException("Please log in again.");
        }
        // A login of the same moment can create a token after the admin has deleted all of them
        if (stored.getUser().isBlocked()) {
            refreshTokenRepository.deleteSession(stored.getSessionId());
            throw new LoginFailedException("Please log in again.");
        }
        stored.markUsed();
        return createTokens(stored.getUser(), stored.getSessionId());
    }

    @Transactional
    public void logout(String refreshToken) {
        refreshTokenRepository.findAndLock(SecretToken.hash(refreshToken))
                .ifPresent(stored -> refreshTokenRepository.deleteSession(stored.getSessionId()));
    }

    /**
     * Also ends every login of this user, because an old login may belong to a thief.
     * For the same reason, a link to a new email address must not work any more.
     * The event sends an email. So the customer notices it if somebody else changed the password.
     */
    @Transactional
    public void changePassword(User user, String newPassword) {
        user.changePassword(hashPassword(newPassword));
        refreshTokenRepository.deleteByUser(user);
        emailChangeTokenRepository.deleteByUser(user);
        if (user.getRole() == Role.CUSTOMER) {
            customerEventService.passwordChanged(user.getId());
        }
    }

    private String hashPassword(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BusinessRuleException("PASSWORD_TOO_LONG", "Please choose a shorter password."); // bcrypt limit
        }
        return passwordEncoder.encode(password);
    }

    private LoginResult createTokens(User user, String sessionId) {
        String refreshToken = SecretToken.create();

        Instant expiresAt = Instant.now().plus(properties.refreshTokenValidFor());
        refreshTokenRepository.save(new RefreshToken(user, sessionId, SecretToken.hash(refreshToken), expiresAt));
        return new LoginResult(tokenService.createUserToken(user), refreshToken);
    }

    public static String cleanEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
