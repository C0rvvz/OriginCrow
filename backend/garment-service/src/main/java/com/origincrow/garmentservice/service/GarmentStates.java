package com.origincrow.garmentservice.service;

import java.util.Set;

/**
 * Vocabulario de estados de una prenda individual.
 *
 * Producción: CREADA -> EN_PRODUCCION -> EN_CALIDAD -> APROBADA | RECHAZADA
 *             (RECHAZADA vuelve a EN_PRODUCCION para corregirse)
 * Comercial:  NO_DISPONIBLE <-> DISPONIBLE -> VENDIDA -> ENTREGADA
 *             DISPONIBLE -> RESERVADA (pedido online) -> VENDIDA | DISPONIBLE
 */
public final class GarmentStates {

    // Estado de producción
    public static final String CREADA = "CREADA";
    public static final String EN_PRODUCCION = "EN_PRODUCCION";
    public static final String EN_CALIDAD = "EN_CALIDAD";
    public static final String APROBADA = "APROBADA";
    public static final String RECHAZADA = "RECHAZADA";

    // Estado comercial
    public static final String NO_DISPONIBLE = "NO_DISPONIBLE";
    public static final String DISPONIBLE = "DISPONIBLE";
    public static final String RESERVADA = "RESERVADA";
    public static final String VENDIDA = "VENDIDA";
    public static final String ENTREGADA = "ENTREGADA";

    // Ubicaciones
    public static final String PRODUCCION = "PRODUCCION";
    public static final String BODEGA = "BODEGA";
    public static final String TIENDA_FISICA = "TIENDA_FISICA";
    public static final String VENTA_ONLINE = "VENTA_ONLINE";
    public static final String CLIENTE = "CLIENTE";

    // Canales de venta
    public static final String CANAL_TIENDA_FISICA = "TIENDA_FISICA";
    public static final String CANAL_ONLINE = "ONLINE";

    public static final Set<String> PRODUCTION_STATES = Set.of(CREADA, EN_PRODUCCION, EN_CALIDAD, APROBADA, RECHAZADA);
    public static final Set<String> COMMERCIAL_STATES = Set.of(NO_DISPONIBLE, DISPONIBLE, RESERVADA, VENDIDA, ENTREGADA);
    public static final Set<String> LOCATIONS = Set.of(PRODUCCION, BODEGA, TIENDA_FISICA, VENTA_ONLINE, CLIENTE);
    public static final Set<String> SOLD_STATES = Set.of(VENDIDA, ENTREGADA);

    private GarmentStates() {
    }
}
