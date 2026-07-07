package com.origincrow.reportservice.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

@Service
public class ReportJwtService {

    private static final String ROLE_PREFIX = "ROLE_";

    private final RestClient restClient;

    @Value("${AUTH_SERVICE_URL:http://localhost:8081}")
    private String authServiceUrl;

    @Value("${reports.allowed-roles:ADMIN,ADMINISTRADOR}")
    private String allowedRoles;

    public ReportJwtService(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    public boolean hasAdministrativeAccess(String token) {
        AuthValidationResponse validationResponse = validateTokenWithAuthService(token);

        String normalizedRole = normalizeRole(validationResponse.rol());

        return getAllowedRoles().contains(normalizedRole);
    }

    private AuthValidationResponse validateTokenWithAuthService(String token) {
        try {
            AuthValidationResponse response = restClient.get()
                    .uri(authServiceUrl + "/api/auth/validate")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .retrieve()
                    .body(AuthValidationResponse.class);

            if (response == null || !Boolean.TRUE.equals(response.valid())) {
                throw new IllegalArgumentException("Token inválido o expirado");
            }

            return response;

        } catch (HttpClientErrorException.Unauthorized exception) {
            throw new IllegalArgumentException("Token inválido o expirado", exception);

        } catch (RestClientException exception) {
            throw new IllegalArgumentException("No se pudo validar el token", exception);
        }
    }

    private List<String> getAllowedRoles() {
        return Arrays.stream(allowedRoles.split(","))
                .map(this::normalizeRole)
                .toList();
    }

    private String normalizeRole(String role) {
        if (role == null) {
            return "";
        }

        return role
                .replace(ROLE_PREFIX, "")
                .trim()
                .toUpperCase(Locale.ROOT);
    }

    private record AuthValidationResponse(
            Boolean valid,
            String correo,
            String rol,
            Integer estado
    ) {
    }
}