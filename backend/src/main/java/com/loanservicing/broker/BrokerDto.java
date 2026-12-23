package com.loanservicing.broker;
public record BrokerDto(Long id, Long userId, String name, String email, String phone, String maskedAccountNumber) {}
