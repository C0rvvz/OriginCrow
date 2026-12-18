package com.origincrow.authservice.config;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class RoleNames {

    public static final String CLIENTE = "CLIENTE";
    public static final String ADMINISTRADOR = "ADMINISTRADOR";
    public static final String PRODUCCION = "PRODUCCION";
    public static final String CALIDAD = "CALIDAD";
    public static final String TIENDA_FISICA = "TIENDA_FISICA";

    /** Roles del sistema con su descripción, en el orden en que se crean. */
    public static final Map<String, String> ALL = createAll();

    private RoleNames() {
    }

    private static Map<String, String> createAll() {
        Map<String, String> roles = new LinkedHashMap<>();
        roles.put(CLIENTE, "Usuario cliente de la plataforma");
        roles.put(ADMINISTRADOR, "Administrador de marca");
        roles.put(PRODUCCION, "Operario de producción");
        roles.put(CALIDAD, "Encargado de control de calidad");
        roles.put(TIENDA_FISICA, "Encargado de tienda física");
        return Collections.unmodifiableMap(roles);
    }
}
