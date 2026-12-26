package com.shop.identity.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;

@Entity
@Table(name = "users")
public class User {

    /** This id is the "customer id" in all other services. */
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    private String email;
    private String passwordHash;
    private String fullName;

    @Enumerated(EnumType.STRING)
    private Role role;

    private Instant createdAt;
    private Instant blockedAt;
    private String blockReason;

    /** Hibernate counts the changes. So a new password cannot overwrite a block of the same moment. */
    @Version
    private long version;

    protected User() {
        // JPA needs an empty constructor
    }

    public User(String email, String passwordHash, String fullName, Role role) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.role = role;
        this.createdAt = Instant.now();
    }

    public void changePassword(String newPasswordHash) {
        this.passwordHash = newPasswordHash;
    }

    public void changeEmail(String newEmail) {
        this.email = newEmail;
    }

    public void changeName(String newFullName) {
        this.fullName = newFullName;
    }

    public boolean isBlocked() {
        return blockedAt != null;
    }

    public void block(String reason) {
        if (isBlocked()) {
            throw new BusinessRuleException("ALREADY_BLOCKED", "This customer is already blocked.");
        }
        blockedAt = Instant.now();
        blockReason = reason;
    }

    public void unblock() {
        if (!isBlocked()) {
            throw new BusinessRuleException("NOT_BLOCKED", "This customer is not blocked.");
        }
        blockedAt = null;
        blockReason = null;
    }

    public String getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getFullName() {
        return fullName;
    }

    public Role getRole() {
        return role;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getBlockedAt() {
        return blockedAt;
    }

    public String getBlockReason() {
        return blockReason;
    }

    public long getVersion() {
        return version;
    }
}
