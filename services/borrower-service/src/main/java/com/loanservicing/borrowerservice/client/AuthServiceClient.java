
package com.loanservicing.borrowerservice.client;

import com.loanservicing.borrowerservice.dto.CreateBorrowerUserRequest;
import com.loanservicing.borrowerservice.dto.CreateBorrowerUserResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(
        name = "auth-service",
        url = "${services.auth.url}"
)
public interface AuthServiceClient {

    @PostMapping("/api/v1/auth/borrowers")
    CreateBorrowerUserResponse createBorrowerUser(
            @RequestHeader("X-Service-Api-Key") String apiKey,
            @RequestBody CreateBorrowerUserRequest request
    );
}
