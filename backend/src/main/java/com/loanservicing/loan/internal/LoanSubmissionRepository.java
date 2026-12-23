package com.loanservicing.loan.internal;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;
interface LoanSubmissionRepository extends JpaRepository<LoanSubmission,Long> {
    List<LoanSubmission> findByBrokerIdOrderByIdDesc(Long brokerId);
    List<LoanSubmission> findAllByOrderByIdDesc();
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select s from LoanSubmission s where s.id=:id")
    Optional<LoanSubmission> lockById(@Param("id") Long id);
}
