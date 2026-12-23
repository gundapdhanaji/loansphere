
package com.loanservicing.authservice.repository;

import com.loanservicing.authservice.entity.LoginOtpChallenge;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LoginOtpChallengeRepository
        extends JpaRepository<LoginOtpChallenge, Long> {

    List<LoginOtpChallenge> findByUser_IdAndConsumedFalseOrderByCreatedAtDesc(
            Long userId);
}
