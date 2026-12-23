package com.loanservicing.borrowerservice.security;

import java.io.IOException;
import java.util.Set;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Set<String> ALLOWED_ROLES =
            Set.of("ADMIN", "CSR", "LENDER","BROKER", "BORROWER");

    private final JwtService jwtService;

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String authorizationHeader =
                request.getHeader("Authorization");
        System.out.println(
                "Authorization header present: "
                        + (authorizationHeader != null)
        );

        System.out.println(
                "Bearer prefix valid: "
                        + (authorizationHeader != null
                        && authorizationHeader.startsWith("Bearer "))
        );

        if (authorizationHeader != null
                && authorizationHeader.startsWith("Bearer ")
                && SecurityContextHolder.getContext()
                .getAuthentication() == null) {

            String token = authorizationHeader.substring(7);

            try {
                Claims claims =
                        jwtService.validateAndExtractClaims(token);

                String role = claims.get("role", String.class);

                if (role != null && ALLOWED_ROLES.contains(role)) {
                    String email = claims.getSubject();

                    var authentication =
                            new UsernamePasswordAuthenticationToken(
                                    email,
                                    null,
                                    Set.of(new SimpleGrantedAuthority(
                                            "ROLE_" + role)));

                    SecurityContextHolder.getContext()
                            .setAuthentication(authentication);
                }

            } catch (JwtException | IllegalArgumentException ex) {

                System.out.println(
                        "JWT validation failed: "
                                + ex.getClass().getSimpleName()
                );

                SecurityContextHolder.clearContext();

            }
        }

        filterChain.doFilter(request, response);
    }
}