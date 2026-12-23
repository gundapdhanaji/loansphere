package com.loanservicing.broker;
import com.loanservicing.common.BankDetails;
import java.util.Optional;
import java.util.List;
public interface BrokerApi {
    BrokerDto create(CreateBrokerRequest request);
    BrokerDto get(Long id);
    List<BrokerDto> findAll();
    Optional<BrokerDto> findByUserId(Long userId);
    BankDetails getBankDetails(Long id);
}
