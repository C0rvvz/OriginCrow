package com.origincrow.reportservice.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
@RequiredArgsConstructor
public class ReportAccessFilter extends OncePerRequestFilter {

    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";

    private static final List<String> ADMIN_REPORT_PATHS = List.of(
            "/api/reports/summary",
            "/api/reports/sales-by-channel",
            "/api/reports/available-garments",
            "/api/reports/garments-by-production-status",
            "/api/reports/customers-general"
    );

    private final ReportJwtService reportJwtService;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();

        return ADMIN_REPORT_PATHS.stream()
                .noneMatch(path::startsWith);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }

        String authorizationHeader = request.getHeader(AUTHORIZATION_HEADER);

        if (authorizationHeader == null || !authorizationHeader.startsWith(BEARER_PREFIX)) {
            writeErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED,
                    "Token de autorización requerido");
            return;
        }

        String token = authorizationHeader.substring(BEARER_PREFIX.length());

        try {
            if (!reportJwtService.hasAdministrativeAccess(token)) {
                writeErrorResponse(response, HttpServletResponse.SC_FORBIDDEN,
                        "No tiene permisos para consultar reportes administrativos");
                return;
            }

            filterChain.doFilter(request, response);

        } catch (Exception exception) {
            writeErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED,
                    "Token inválido o expirado");
        }
    }

    private void writeErrorResponse(
            HttpServletResponse response,
            int status,
            String message
    ) throws IOException {

        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");

        response.getWriter().write("""
                {
                  "mensaje": "%s",
                  "estado": %d
                }
                """.formatted(message, status));
    }
}