package com.loanservicing.broker.internal;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
interface BrokerRepository extends JpaRepository<Broker,Long> {
    Optional<Broker> findByUserId(Long userId);
}
