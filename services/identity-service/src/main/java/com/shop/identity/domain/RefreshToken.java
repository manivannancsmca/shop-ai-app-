package com.shop.identity.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

/** Can be used only once, to get a new access token and a new refresh token. */
@Entity
@Table(name = "refresh_tokens")
public class RefreshToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

    /** All tokens that come from one login have the same session id. */
    private String sessionId;

    private String tokenHash;
    private boolean used;
    private Instant expiresAt;

    protected RefreshToken() {
        // JPA needs an empty constructor
    }

    public RefreshToken(User user, String sessionId, String tokenHash, Instant expiresAt) {
        this.user = user;
        this.sessionId = sessionId;
        this.tokenHash = tokenHash;
        this.used = false;
        this.expiresAt = expiresAt;
    }

    public void markUsed() {
        this.used = true;
    }

    public boolean isExpired() {
        return Instant.now().isAfter(expiresAt);
    }

    public User getUser() {
        return user;
    }

    public String getSessionId() {
        return sessionId;
    }

    public boolean isUsed() {
        return used;
    }
}
