package com.shop.identity.application;

import com.shop.identity.domain.PasswordResetToken;
import com.shop.identity.domain.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Optional;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {

    boolean existsByUserAndCreatedAtAfter(User user, Instant time);

    /** Locks the row, so one link cannot be used twice at the same moment. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from PasswordResetToken t where t.tokenHash = :tokenHash")
    Optional<PasswordResetToken> findAndLock(String tokenHash);

    @Modifying
    @Query("delete from PasswordResetToken t where t.user = :user")
    void deleteByUser(User user);

    @Modifying
    @Query("delete from PasswordResetToken t where t.expiresAt < :time")
    int deleteExpiredBefore(Instant time);
}
