package com.loanservicing.auth.internal;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.HttpStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
@RestController @RequestMapping("/api/v1/admin/users") @RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
class AccountStatusController {
    private final AuthService auth;
    record Status(@NotNull Boolean enabled){}
    @PatchMapping("/{userId}/status") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void update(@PathVariable Long userId,@Valid @RequestBody Status status){auth.setAccountEnabled(userId,status.enabled());}
}
