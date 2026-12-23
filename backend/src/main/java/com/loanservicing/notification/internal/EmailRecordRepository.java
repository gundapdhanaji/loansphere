package com.loanservicing.notification.internal;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import java.time.Instant;
import java.util.*;
interface EmailRecordRepository extends JpaRepository<EmailRecord,Long> {
    boolean existsByEventKey(String eventKey);
    @Query("select e.id from EmailRecord e where e.status in ('PENDING','RETRY') and e.nextAttemptAt <= :now order by e.id")
    List<Long> ready(@Param("now") Instant now,Pageable page);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select e from EmailRecord e where e.id=:id")
    Optional<EmailRecord> lock(@Param("id") Long id);
}
