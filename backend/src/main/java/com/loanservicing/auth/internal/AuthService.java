package com.loanservicing.auth.internal;

import com.loanservicing.auth.AuthApi;
import com.loanservicing.auth.Role;
import com.loanservicing.common.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@Service
@RequiredArgsConstructor
public class AuthService implements AuthApi {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthSessionStore sessions;

    @Override
    @Transactional
    public Long createUser(String email, String rawPassword, Role role) {

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new BusinessException("A user with email " + email + " already exists");
        }
        User user = new User();
        user.setEmail(email.toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setRole(role);
        return userRepository.save(user).getId();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean emailExists(String email) {
        return userRepository.existsByEmailIgnoreCase(email);
    }

    /**
     * hosptital-style login: POST /api/v1/auth/get_auth_token {username, password}.
     * "username" is the email address, like in hosptital.
     */
    @Transactional
    public AuthTokenResponse issueToken(AuthTokenRequest request) {
        User user = userRepository.findOneByEmailIgnoreCase(request.username())
                .filter(User::isEnabled)
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
                // Same message for "no such user" and "wrong password" - don't reveal which emails exist
                .orElseThrow(() -> new BadCredentialsException("Invalid email and/or password"));

        user.setTokenVersion(Math.incrementExact(user.getTokenVersion()));
        userRepository.saveAndFlush(user);
        var sid=java.util.UUID.randomUUID(); var now=java.time.Instant.now();
        sessions.create(sid,user.getId(),user.getTokenVersion(),jwtService.expiresAt(now));
        String token = jwtService.createToken(user,sid,now);
        // is_trusted = true: no OTP step locally (hosptital asks for an OTP on untrusted devices)
        return new AuthTokenResponse(token, user.getId(), user.getEmail(), user.getEmail(),
                user.getRole().name(), jwtService.expirationMillis(), new AuthTokenResponse.AxiosData(true));
    }
    public void recordActivity(java.util.UUID sid,long uid){if(!sessions.touch(sid,uid))throw new BadCredentialsException("Session expired");}
    public void logout(java.util.UUID sid,long uid){sessions.revoke(sid,uid);}
    @Transactional
    public void setAccountEnabled(Long uid,boolean enabled){
        User user=userRepository.findOneById(uid).orElseThrow(()->new com.loanservicing.common.NotFoundException("User not found"));
        if(user.getRole()==Role.ADMIN)throw new org.springframework.security.access.AccessDeniedException("Admin account status cannot be changed");
        if(user.isEnabled()!=enabled){user.setEnabled(enabled);user.setTokenVersion(Math.incrementExact(user.getTokenVersion()));userRepository.saveAndFlush(user);}
    }
}
