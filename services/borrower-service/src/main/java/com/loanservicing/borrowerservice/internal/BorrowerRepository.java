
package com.loanservicing.borrowerservice.internal;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BorrowerRepository
        extends JpaRepository<Borrower, Long> {

    Optional<Borrower> findByUserId(Long userId);

    boolean existsByEmailIgnoreCase(String email);
}
