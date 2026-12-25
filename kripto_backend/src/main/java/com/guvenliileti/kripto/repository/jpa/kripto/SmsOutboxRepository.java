package com.guvenliileti.kripto.repository.jpa.kripto;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import com.guvenliileti.kripto.entity.smscode.SmsOutbox;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface SmsOutboxRepository extends JpaRepository<SmsOutbox, Long> {
    List<SmsOutbox> findTop25ByStatusInAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(
            List<String> statuses, LocalDateTime now);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update SmsOutbox entry
            set entry.status = 'PROCESSING',
                entry.attemptCount = entry.attemptCount + 1,
                entry.nextAttemptAt = :leaseUntil,
                entry.updatedAt = :now
            where entry.id = :id
              and ((entry.status = 'PENDING' and entry.nextAttemptAt <= :now)
                or (entry.status = 'PROCESSING' and entry.nextAttemptAt <= :now))
            """)
    int claim(@Param("id") Long id, @Param("now") LocalDateTime now,
              @Param("leaseUntil") LocalDateTime leaseUntil);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update SmsOutbox entry
            set entry.status = 'SENT',
                entry.lastError = null,
                entry.updatedAt = :now
            where entry.id = :id and entry.status = 'PROCESSING'
            """)
    int markSent(@Param("id") Long id, @Param("now") LocalDateTime now);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update SmsOutbox entry
            set entry.status = :status,
                entry.nextAttemptAt = :nextAttemptAt,
                entry.lastError = :lastError,
                entry.updatedAt = :now
            where entry.id = :id and entry.status = 'PROCESSING'
            """)
    int markDeliveryFailure(@Param("id") Long id, @Param("status") String status,
                            @Param("nextAttemptAt") LocalDateTime nextAttemptAt,
                            @Param("lastError") String lastError,
                            @Param("now") LocalDateTime now);
}
