package com.loanservicing.auth.internal;

import com.loanservicing.auth.AuthenticatedUser;
import com.loanservicing.auth.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Optional;

/**
 * Creates and reads JWT tokens - same approach as hosptital:
 * token returned by /api/v1/auth/get_auth_token, valid for the configured absolute duration, sent back in the "jwt" header.
 */
@Component
public class JwtService {

    private final SecretKey key;
    private final long expirationMillis;
    private final AuthSessionStore sessions;

    JwtService(@Value("${app.jwt.secret}") String secret,
               @Value("${app.jwt.expiration}") long expirationMillis, AuthSessionStore sessions) {
        if (secret.length() < 32) {
            throw new IllegalStateException("app.jwt.secret must be at least 32 characters");
        }
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMillis = expirationMillis;
        this.sessions = sessions;
    }

    String createToken(User user, java.util.UUID sid, Instant now) {
        return Jwts.builder()
                .subject(String.valueOf(user.getId()))
                .claim("email", user.getEmail())
                .claim("role", user.getRole().name())
                .claim("sid",sid.toString()).claim("tokenVersion",user.getTokenVersion())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt(now)))
                .signWith(key)
                .compact();
    }

    Instant expiresAt(Instant issuedAt) {
        return issuedAt.plus(expirationMillis, ChronoUnit.MILLIS);
    }

    long expirationMillis() {
        return expirationMillis;
    }

    record VerifiedSession(AuthenticatedUser user,java.util.UUID sid) {}
    Optional<VerifiedSession> parseSession(String token){
        try {
            Claims c=Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
            String sidValue=c.get("sid",String.class); Integer version=c.get("tokenVersion",Integer.class); String roleValue=c.get("role",String.class);
            if(sidValue==null||version==null||roleValue==null||c.getExpiration()==null)return Optional.empty();
            long uid=Long.parseLong(c.getSubject()); var sid=java.util.UUID.fromString(sidValue); var role=Role.valueOf(roleValue);
            if(!sessions.active(sid,uid,version,role))return Optional.empty();
            return Optional.of(new VerifiedSession(new AuthenticatedUser(uid,c.get("email",String.class),role),sid));
        } catch(JwtException|IllegalArgumentException e){return Optional.empty();}
    }
    Optional<AuthenticatedUser> parse(String token){return parseSession(token).map(VerifiedSession::user);}
}
