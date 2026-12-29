package com.origincrow.apigateway.config;

import com.origincrow.apigateway.security.AccessPolicy;
import com.origincrow.apigateway.security.AuthValidationClient;
import com.origincrow.apigateway.security.CloudflareAccessVerifier;
import com.origincrow.apigateway.security.GatewayAuthFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

import java.util.Arrays;
import java.util.List;

/**
 * Registra los filtros del gateway en orden:
 * 1. CORS (responde los preflight y agrega cabeceras también a los errores 401/403).
 * 2. Seguridad (token + roles).
 */
@Configuration
public class GatewayFiltersConfig {

    @Bean
    public CorsConfiguration corsConfiguration(
            @Value("${app.cors.allowed-origins:http://localhost:5173}") String allowedOrigins
    ) {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(parseOrigins(allowedOrigins));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        configuration.setAllowCredentials(false);
        configuration.setMaxAge(3600L);
        return configuration;
    }

    @Bean
    public FilterRegistrationBean<CorsFilter> corsFilterRegistration(CorsConfiguration corsConfiguration) {
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", corsConfiguration);

        FilterRegistrationBean<CorsFilter> registration = new FilterRegistrationBean<>(new CorsFilter(source));
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return registration;
    }

    @Bean
    public FilterRegistrationBean<GatewayAuthFilter> gatewayAuthFilterRegistration(
            AccessPolicy accessPolicy,
            AuthValidationClient authValidationClient,
            @Value("${app.zero-trust.team-domain:}") String dominioEquipo,
            @Value("${app.zero-trust.aud:}") String audiencia,
            @Value("${app.zero-trust.mismo-correo:true}") boolean mismoCorreo
    ) {
        CloudflareAccessVerifier access = new CloudflareAccessVerifier(dominioEquipo, audiencia);
        FilterRegistrationBean<GatewayAuthFilter> registration =
                new FilterRegistrationBean<>(new GatewayAuthFilter(accessPolicy, authValidationClient, access, mismoCorreo));
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 10);
        return registration;
    }

    static List<String> parseOrigins(String allowedOrigins) {
        return Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .toList();
    }
}
