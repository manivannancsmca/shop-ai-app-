package com.shop.identity.api;

import com.shop.identity.application.AccountDeletedEmailService;
import com.shop.identity.application.AccountService;
import com.shop.identity.application.AuthService;
import com.shop.identity.application.IdentityProperties;
import com.shop.identity.application.LoginFailedException;
import com.shop.identity.application.LoginResult;
import com.shop.identity.domain.User;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

/**
 * The browser gets two tokens:
 * - the access token, in the answer. It is valid for 15 minutes.
 * - the refresh token, in a cookie that JavaScript cannot read. It gets the next access token.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final String COOKIE = "refresh_token";

    private final AuthService authService;
    private final AccountService accountService;
    private final AccountDeletedEmailService accountDeletedEmailService;
    private final IdentityProperties properties;

    public AuthController(AuthService authService, AccountService accountService,
                          AccountDeletedEmailService accountDeletedEmailService, IdentityProperties properties) {
        this.authService = authService;
        this.accountService = accountService;
        this.accountDeletedEmailService = accountDeletedEmailService;
        this.properties = properties;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public RegisterResponse register(@Valid @RequestBody RegisterRequest request) {
        User user = authService.register(request.email(), request.password(), request.fullName());
        return new RegisterResponse(user.getId(), user.getEmail(), user.getFullName());
    }

    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest request) {
        return answer(authService.login(request.email(), request.password()));
    }

    /** Call this when the access token has expired. The browser sends the cookie by itself. */
    @PostMapping("/refresh")
    public ResponseEntity<TokenResponse> refresh(@CookieValue(name = COOKIE, required = false) String refreshToken) {
        if (refreshToken == null) {
            throw new LoginFailedException("Please log in again.");
        }
        return answer(authService.refresh(refreshToken));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@CookieValue(name = COOKIE, required = false) String refreshToken) {
        if (refreshToken != null) {
            authService.logout(refreshToken);
        }
        return deleteCookie();
    }

    // The next four need the login of a customer, see SecurityConfig

    @GetMapping("/account")
    public AccountResponse account(@AuthenticationPrincipal Jwt login) {
        return toResponse(accountService.get(login.getSubject()));
    }

    @PutMapping("/account")
    public AccountResponse changeName(@AuthenticationPrincipal Jwt login, @Valid @RequestBody ChangeNameRequest request) {
        return toResponse(accountService.changeName(login.getSubject(), request.fullName()));
    }

    @PostMapping("/change-password")
    public ResponseEntity<TokenResponse> changePassword(@AuthenticationPrincipal Jwt login,
                                                        @Valid @RequestBody ChangePasswordRequest request) {
        return answer(accountService.changePassword(login.getSubject(), request.currentPassword(), request.newPassword()));
    }

    /** POST, because a DELETE call should have no body. */
    @PostMapping("/delete-account")
    public ResponseEntity<Void> deleteAccount(@AuthenticationPrincipal Jwt login,
                                              @Valid @RequestBody DeleteAccountRequest request) {
        User deleted = accountService.delete(login.getSubject(), request.password());
        accountDeletedEmailService.send(deleted.getEmail(), deleted.getFullName());
        return deleteCookie();
    }

    private AccountResponse toResponse(User customer) {
        return new AccountResponse(customer.getEmail(), customer.getFullName());
    }

    private ResponseEntity<Void> deleteCookie() {
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO))
                .build();
    }

    private ResponseEntity<TokenResponse> answer(LoginResult result) {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie(result.refreshToken(), properties.refreshTokenValidFor()))
                .body(new TokenResponse(result.accessToken(), properties.accessTokenValidFor().toSeconds()));
    }

    private String cookie(String value, Duration maxAge) {
        return ResponseCookie.from(COOKIE, value)
                .httpOnly(true)      // JavaScript cannot read it
                .secure(true)        // only over HTTPS (browsers also allow localhost)
                .sameSite("Strict")  // other websites cannot use it
                .path("/api/auth")   // sent only to this controller
                .maxAge(maxAge)
                .build()
                .toString();
    }
}
