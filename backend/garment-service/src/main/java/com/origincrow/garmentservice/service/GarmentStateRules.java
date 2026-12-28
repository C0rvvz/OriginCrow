package com.origincrow.garmentservice.service;

import com.origincrow.garmentservice.exception.BusinessException;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static com.origincrow.garmentservice.service.GarmentStates.APROBADA;
import static com.origincrow.garmentservice.service.GarmentStates.CREADA;
import static com.origincrow.garmentservice.service.GarmentStates.DISPONIBLE;
import static com.origincrow.garmentservice.service.GarmentStates.EN_CALIDAD;
import static com.origincrow.garmentservice.service.GarmentStates.EN_PRODUCCION;
import static com.origincrow.garmentservice.service.GarmentStates.ENTREGADA;
import static com.origincrow.garmentservice.service.GarmentStates.NO_DISPONIBLE;
import static com.origincrow.garmentservice.service.GarmentStates.PRODUCCION;
import static com.origincrow.garmentservice.service.GarmentStates.RECHAZADA;
import static com.origincrow.garmentservice.service.GarmentStates.RESERVADA;
import static com.origincrow.garmentservice.service.GarmentStates.VENDIDA;

/**
 * Reglas de cambio de estado de una prenda. Evita, por ejemplo, poner a la venta
 * una prenda que no pasó control de calidad o modificar una prenda ya vendida.
 */
public final class GarmentStateRules {

    private static final Map<String, Set<String>> PRODUCTION_TRANSITIONS = Map.of(
            CREADA, Set.of(EN_PRODUCCION),
            EN_PRODUCCION, Set.of(EN_CALIDAD),
            EN_CALIDAD, Set.of(APROBADA, RECHAZADA),
            RECHAZADA, Set.of(EN_PRODUCCION),
            APROBADA, Set.of()
    );

    private GarmentStateRules() {
    }

    /** Resultado final de aplicar un cambio: los tres valores que quedarán en la prenda. */
    public record Target(String estadoProduccion, String estadoComercial, String ubicacionActual) {
    }

    /**
     * Valida el cambio pedido y devuelve los valores finales.
     * Un campo nulo o vacío en la petición significa "no cambiar".
     */
    public static Target resolve(
            String currentProduccion,
            String currentComercial,
            String currentUbicacion,
            String requestedProduccion,
            String requestedComercial,
            String requestedUbicacion
    ) {
        String newProduccion = valueOrCurrent(requestedProduccion, currentProduccion);
        String newComercial = valueOrCurrent(requestedComercial, currentComercial);
        String newUbicacion = valueOrCurrent(requestedUbicacion, currentUbicacion);

        requireKnown(newProduccion, GarmentStates.PRODUCTION_STATES, "estado de producción");
        requireKnown(newComercial, GarmentStates.COMMERCIAL_STATES, "estado comercial");
        requireKnown(newUbicacion, GarmentStates.LOCATIONS, "ubicación");

        if (RESERVADA.equals(currentComercial)) {
            boolean unchanged = Objects.equals(newProduccion, currentProduccion)
                    && Objects.equals(newComercial, currentComercial)
                    && Objects.equals(newUbicacion, currentUbicacion);
            if (!unchanged) {
                throw new BusinessException("La prenda está reservada por un pedido online; "
                        + "espere a que se pague o se libere la reserva");
            }
            return new Target(currentProduccion, currentComercial, currentUbicacion);
        }

        if (GarmentStates.SOLD_STATES.contains(currentComercial)) {
            return resolveSoldGarment(currentProduccion, currentComercial, currentUbicacion,
                    newProduccion, newComercial, newUbicacion);
        }

        if (!Objects.equals(newProduccion, currentProduccion)) {
            Set<String> allowed = PRODUCTION_TRANSITIONS.getOrDefault(currentProduccion, Set.of());
            if (!allowed.contains(newProduccion)) {
                throw new BusinessException("No se puede pasar la prenda de " + currentProduccion
                        + " a " + newProduccion);
            }
        }

        if (RECHAZADA.equals(newProduccion)) {
            newComercial = NO_DISPONIBLE;
        }

        if (!Objects.equals(newComercial, currentComercial)) {
            if (VENDIDA.equals(newComercial) || ENTREGADA.equals(newComercial)) {
                throw new BusinessException("Las ventas se registran desde el módulo de ventas");
            }
            if (RESERVADA.equals(newComercial)) {
                throw new BusinessException("Las reservas se registran desde la tienda online");
            }
        }

        if (DISPONIBLE.equals(newComercial)) {
            if (!APROBADA.equals(newProduccion)) {
                throw new BusinessException(
                        "Solo una prenda aprobada por control de calidad puede estar disponible para la venta");
            }
            if (PRODUCCION.equals(newUbicacion)) {
                throw new BusinessException(
                        "Asigne la prenda a bodega, tienda física o venta online antes de ponerla a la venta");
            }
        }

        return new Target(newProduccion, newComercial, newUbicacion);
    }

    /** Una prenda vendida solo puede marcarse como entregada al cliente. */
    private static Target resolveSoldGarment(
            String currentProduccion,
            String currentComercial,
            String currentUbicacion,
            String newProduccion,
            String newComercial,
            String newUbicacion
    ) {
        boolean sameProduction = Objects.equals(newProduccion, currentProduccion);
        boolean sameState = Objects.equals(newComercial, currentComercial);
        boolean sameLocation = Objects.equals(newUbicacion, currentUbicacion);

        if (sameProduction && sameState && sameLocation) {
            return new Target(currentProduccion, currentComercial, currentUbicacion);
        }

        boolean isDelivery = VENDIDA.equals(currentComercial)
                && ENTREGADA.equals(newComercial)
                && sameProduction
                && (sameLocation || GarmentStates.CLIENTE.equals(newUbicacion));

        if (!isDelivery) {
            throw new BusinessException("La prenda ya fue vendida; solo se puede marcar como entregada");
        }

        return new Target(currentProduccion, ENTREGADA, GarmentStates.CLIENTE);
    }

    private static String valueOrCurrent(String requested, String current) {
        return requested == null || requested.isBlank() ? current : requested.trim().toUpperCase(Locale.ROOT);
    }

    private static void requireKnown(String value, Set<String> allowed, String fieldName) {
        if (value != null && !allowed.contains(value)) {
            throw new BusinessException("Valor no válido para " + fieldName + ": " + value);
        }
    }
}
