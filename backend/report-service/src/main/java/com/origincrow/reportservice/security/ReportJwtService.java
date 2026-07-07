package com.origincrow.reportservice.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class ReportJwtService {

    @Value("${app.jwt.secret}")
    private String jwtSecret;

    @Value("${reports.allowed-roles:ADMIN,ADMINISTRADOR}")
    private String allowedRoles;

    public boolean hasAdministrativeAccess(String token) {
        List<String> tokenRoles = extractRoles(token);

        return tokenRoles.stream()
                .map(this::normalizeRole)
                .anyMatch(role -> getAllowedRoles().contains(role));
    }

    private List<String> extractRoles(String token) {
        Claims claims = extractClaims(token);

        List<String> roles = new ArrayList<>();

        addClaimValueToRoles(roles, claims.get("role"));
        addClaimValueToRoles(roles, claims.get("rol"));
        addClaimValueToRoles(roles, claims.get("roles"));
        addClaimValueToRoles(roles, claims.get("authorities"));

        return roles;
    }

    private Claims extractClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private SecretKey getSigningKey() {
        byte[] keyBytes = jwtSecret.getBytes(StandardCharsets.UTF_8);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    private List<String> getAllowedRoles() {
        return List.of(allowedRoles.split(","))
                .stream()
                .map(this::normalizeRole)
                .toList();
    }

    private String normalizeRole(String role) {
        if (role == null) {
            return "";
        }

        return role
                .replace("ROLE_", "")
                .trim()
                .toUpperCase(Locale.ROOT);
    }

    @SuppressWarnings("unchecked")
    private void addClaimValueToRoles(List<String> roles, Object claimValue) {
        if (claimValue == null) {
            return;
        }

        if (claimValue instanceof String role) {
            roles.add(role);
            return;
        }

        if (claimValue instanceof Collection<?> collection) {
            for (Object item : collection) {
                addClaimValueToRoles(roles, item);
            }
            return;
        }

        if (claimValue instanceof Map<?, ?> map) {
            Object authority = map.get("authority");
            Object role = map.get("role");
            Object name = map.get("name");

            addClaimValueToRoles(roles, authority);
            addClaimValueToRoles(roles, role);
            addClaimValueToRoles(roles, name);
        }
    }
}