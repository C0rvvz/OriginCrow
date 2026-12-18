package com.origincrow.apigateway.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Locale;

/**
 * Valida el token contra auth-service (/api/auth/validate).
 * Se usa auth-service como única fuente de verdad para que un token
 * revocado con logout deje de funcionar inmediatamente en todo el sistema.
 */
@Component
public class AuthValidationClient {

    private final RestClient restClient;
    private final String authServiceUrl;

    public AuthValidationClient(
            RestClient.Builder restClientBuilder,
            @Value("${AUTH_SERVICE_URL:http://localhost:8081}") String authServiceUrl
    ) {
        this.restClient = restClientBuilder.build();
        this.authServiceUrl = authServiceUrl;
    }

    /**
     * @return el usuario autenticado, o null si el token es inválido, expiró o fue revocado.
     */
    public AuthenticatedUser validate(String token) {
        try {
            ValidationResponse response = restClient.get()
                    .uri(authServiceUrl + "/api/auth/validate")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .retrieve()
                    .body(ValidationResponse.class);

            if (response == null || !Boolean.TRUE.equals(response.valid()) || response.rol() == null) {
                return null;
            }

            String rol = response.rol().replace("ROLE_", "").trim().toUpperCase(Locale.ROOT);

            return new AuthenticatedUser(response.userId(), response.correo(), rol);

        } catch (RestClientException exception) {
            return null;
        }
    }

    record ValidationResponse(Boolean valid, Long userId, String correo, String rol, Integer estado) {
    }
}
