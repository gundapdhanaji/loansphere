package com.loanservicing.authservice.repository;

import com.loanservicing.authservice.entity.PasswordResetChallenge;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PasswordResetChallengeRepository
        extends JpaRepository<PasswordResetChallenge, Long> {

    List<PasswordResetChallenge> findByUser_IdAndConsumedFalseOrderByCreatedAtDesc(
            Long userId);
}
