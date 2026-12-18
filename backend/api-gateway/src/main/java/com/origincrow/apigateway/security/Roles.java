package com.origincrow.apigateway.security;

import java.util.Set;

public final class Roles {

    public static final String ADMINISTRADOR = "ADMINISTRADOR";
    public static final String PRODUCCION = "PRODUCCION";
    public static final String CALIDAD = "CALIDAD";
    public static final String TIENDA_FISICA = "TIENDA_FISICA";
    public static final String CLIENTE = "CLIENTE";

    /** Todos los roles internos de la empresa (empleados). */
    public static final Set<String> STAFF = Set.of(ADMINISTRADOR, PRODUCCION, CALIDAD, TIENDA_FISICA);

    private Roles() {
    }
}
