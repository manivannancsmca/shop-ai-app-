package com.shop.identity.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

/** Belongs to the link in the email to a new address. We delete it when it was used. */
@Entity
@Table(name = "email_change_tokens")
public class EmailChangeToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

    private String newEmail;
    private String tokenHash;
    private Instant createdAt;
    private Instant expiresAt;

    protected EmailChangeToken() {
        // JPA needs an empty constructor
    }

    public EmailChangeToken(User user, String newEmail, String tokenHash, Instant expiresAt) {
        this.user = user;
        this.newEmail = newEmail;
        this.tokenHash = tokenHash;
        this.createdAt = Instant.now();
        this.expiresAt = expiresAt;
    }

    public boolean isExpired() {
        return Instant.now().isAfter(expiresAt);
    }

    public User getUser() {
        return user;
    }

    public String getNewEmail() {
        return newEmail;
    }
}
