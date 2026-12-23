package com.loanservicing.broker;
import jakarta.validation.constraints.*;
public record CreateBrokerRequest(@NotBlank String name, @NotBlank @Email String email,
    @NotBlank @Size(min=8,max=72) String password, String phone,
    @NotBlank @Pattern(regexp="[0-9]{9}") String routingNumber,
    @NotBlank @Pattern(regexp="[0-9]{4,17}") String accountNumber) {}
