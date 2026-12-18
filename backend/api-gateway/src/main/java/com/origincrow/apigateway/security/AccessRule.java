package com.origincrow.apigateway.security;

import org.springframework.http.HttpMethod;
import org.springframework.http.server.PathContainer;
import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;

import java.util.Map;
import java.util.Set;

/**
 * Regla de acceso del gateway.
 *
 * @param methods       métodos HTTP a los que aplica (vacío = todos)
 * @param pattern       patrón de ruta (sintaxis PathPattern de Spring)
 * @param level         tipo de acceso
 * @param roles         roles permitidos cuando level = ROLES
 * @param ownerVariable variable de la ruta que debe coincidir con el id del usuario
 *                      autenticado para que el dueño pueda acceder aunque no tenga el rol
 */
public record AccessRule(
        Set<HttpMethod> methods,
        PathPattern pattern,
        AccessLevel level,
        Set<String> roles,
        String ownerVariable
) {

    private static final PathPatternParser PARSER = new PathPatternParser();

    public enum AccessLevel {
        PUBLIC,
        AUTHENTICATED,
        ROLES
    }

    public static AccessRule publicAccess(String pattern, HttpMethod... methods) {
        return new AccessRule(Set.of(methods), PARSER.parse(pattern), AccessLevel.PUBLIC, Set.of(), null);
    }

    public static AccessRule authenticated(String pattern, HttpMethod... methods) {
        return new AccessRule(Set.of(methods), PARSER.parse(pattern), AccessLevel.AUTHENTICATED, Set.of(), null);
    }

    public static AccessRule roles(String pattern, Set<String> roles, HttpMethod... methods) {
        return new AccessRule(Set.of(methods), PARSER.parse(pattern), AccessLevel.ROLES, roles, null);
    }

    public static AccessRule rolesOrOwner(String pattern, String ownerVariable, Set<String> roles, HttpMethod... methods) {
        return new AccessRule(Set.of(methods), PARSER.parse(pattern), AccessLevel.ROLES, roles, ownerVariable);
    }

    public boolean matches(HttpMethod method, String path) {
        boolean methodMatches = methods.isEmpty() || methods.contains(method);
        return methodMatches && pattern.matches(PathContainer.parsePath(path));
    }

    /** Devuelve el valor de la variable de dueño en la ruta, o null si no aplica. */
    public String extractOwnerValue(String path) {
        if (ownerVariable == null) {
            return null;
        }

        PathPattern.PathMatchInfo info = pattern.matchAndExtract(PathContainer.parsePath(path));

        if (info == null) {
            return null;
        }

        Map<String, String> variables = info.getUriVariables();
        return variables.get(ownerVariable);
    }
}
