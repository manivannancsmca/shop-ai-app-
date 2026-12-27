package com.shop.notification.application;

import com.shop.notification.domain.SupportRequest;
import com.shop.notification.domain.SupportStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface SupportRequestRepository extends JpaRepository<SupportRequest, Long>, JpaSpecificationExecutor<SupportRequest> {

    /** The first question of each conversation. */
    Page<SupportRequest> findByCustomerIdAndFirstIdIsNull(String customerId, Pageable pageable);

    Optional<SupportRequest> findByIdAndCustomerIdAndFirstIdIsNull(Long id, String customerId);

    List<SupportRequest> findByFirstIdInOrderById(List<Long> firstIds);

    @Query("select e from SupportRequest e where e.id = :firstId or e.firstId = :firstId order by e.id")
    List<SupportRequest> findConversation(Long firstId);

    long countByCustomerIdAndStatus(String customerId, SupportStatus status);

    long countByStatus(SupportStatus status);

    Optional<SupportRequest> findFirstByStatusOrderByCreatedAt(SupportStatus status);

    long countByStatusAndCreatedAtBefore(SupportStatus status, Instant time);

    /** Finds the first questions. A conversation stays complete until its last answer is old too. */
    @Query("""
            select e.id from SupportRequest e
            where e.firstId is null and e.answeredAt < :time
              and not exists (select f.id from SupportRequest f
                              where f.firstId = e.id and (f.answeredAt is null or f.answeredAt >= :time))""")
    List<Long> findConversationsAnsweredBefore(Instant time);

    @Modifying
    @Query("delete from SupportRequest e where e.id in :firstIds or e.firstId in :firstIds")
    int deleteConversations(List<Long> firstIds);

    @Modifying
    @Query("delete from SupportRequest e where e.customerId = :customerId")
    void deleteByCustomer(String customerId);
}
