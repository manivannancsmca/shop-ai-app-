package com.shop.identity.application;

import com.shop.identity.domain.RefreshToken;
import com.shop.identity.domain.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    /** Locks the row, so one token cannot be used twice at the same moment. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from RefreshToken t where t.tokenHash = :tokenHash")
    Optional<RefreshToken> findAndLock(String tokenHash);

    @Modifying
    @Query("delete from RefreshToken t where t.sessionId = :sessionId")
    void deleteSession(String sessionId);

    @Modifying
    @Query("delete from RefreshToken t where t.user = :user")
    void deleteByUser(User user);

    @Modifying
    @Query("delete from RefreshToken t where t.expiresAt < :time")
    int deleteExpiredBefore(Instant time);
}
