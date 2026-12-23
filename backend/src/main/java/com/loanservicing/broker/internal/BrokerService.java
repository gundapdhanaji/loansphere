package com.loanservicing.broker.internal;
import com.loanservicing.broker.*;
import com.loanservicing.auth.*;
import com.loanservicing.common.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
@Service @RequiredArgsConstructor
public class BrokerService implements BrokerApi {
    private final BrokerRepository repository;
    private final AuthApi authApi;
    @Transactional public BrokerDto create(CreateBrokerRequest r) {
        Broker b=new Broker(); b.setUserId(authApi.createUser(r.email(),r.password(),Role.BROKER));
        b.setName(r.name()); b.setEmail(r.email().toLowerCase(Locale.ROOT)); b.setPhone(r.phone());
        b.setRoutingNumber(r.routingNumber()); b.setAccountNumber(r.accountNumber());
        return dto(repository.save(b));
    }
    @Transactional(readOnly=true) public BrokerDto get(Long id) { return dto(find(id)); }
    @Transactional(readOnly=true) public List<BrokerDto> findAll() { return repository.findAll().stream().map(this::dto).toList(); }
    @Transactional(readOnly=true) public Optional<BrokerDto> findByUserId(Long userId) { return repository.findByUserId(userId).map(this::dto); }
    @Transactional(readOnly=true) public BankDetails getBankDetails(Long id) { Broker b=find(id); return new BankDetails(b.getName(),b.getRoutingNumber(),b.getAccountNumber()); }
    private Broker find(Long id) { return repository.findById(id).orElseThrow(()->NotFoundException.of("Broker",id)); }
    private BrokerDto dto(Broker b) { return new BrokerDto(b.getId(),b.getUserId(),b.getName(),b.getEmail(),b.getPhone(),BankDetails.mask(b.getAccountNumber())); }
}
