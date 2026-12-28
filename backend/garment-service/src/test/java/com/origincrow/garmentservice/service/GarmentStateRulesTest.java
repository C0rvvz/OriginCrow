package com.origincrow.garmentservice.service;

import com.origincrow.garmentservice.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GarmentStateRulesTest {

    private GarmentStateRules.Target resolve(String prod, String com, String ubic,
                                             String newProd, String newCom, String newUbic) {
        return GarmentStateRules.resolve(prod, com, ubic, newProd, newCom, newUbic);
    }

    @Test
    @DisplayName("Sigue el flujo normal de producción")
    void allowsNormalProductionFlow() {
        assertThat(resolve("CREADA", "NO_DISPONIBLE", "PRODUCCION", "EN_PRODUCCION", null, null).estadoProduccion())
                .isEqualTo("EN_PRODUCCION");
        assertThat(resolve("EN_PRODUCCION", "NO_DISPONIBLE", "PRODUCCION", "EN_CALIDAD", null, null).estadoProduccion())
                .isEqualTo("EN_CALIDAD");
        assertThat(resolve("EN_CALIDAD", "NO_DISPONIBLE", "PRODUCCION", "APROBADA", null, null).estadoProduccion())
                .isEqualTo("APROBADA");
        assertThat(resolve("RECHAZADA", "NO_DISPONIBLE", "PRODUCCION", "EN_PRODUCCION", null, null).estadoProduccion())
                .isEqualTo("EN_PRODUCCION");
    }

    @Test
    @DisplayName("No permite saltarse etapas de producción")
    void rejectsSkippingStages() {
        assertThatThrownBy(() -> resolve("CREADA", "NO_DISPONIBLE", "PRODUCCION", "APROBADA", null, null))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("CREADA a APROBADA");
        assertThatThrownBy(() -> resolve("APROBADA", "NO_DISPONIBLE", "BODEGA", "EN_PRODUCCION", null, null))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("Solo una prenda aprobada y fuera de producción puede estar disponible")
    void availabilityRequiresApprovalAndLocation() {
        assertThatThrownBy(() -> resolve("EN_CALIDAD", "NO_DISPONIBLE", "BODEGA", null, "DISPONIBLE", null))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("control de calidad");
        assertThatThrownBy(() -> resolve("APROBADA", "NO_DISPONIBLE", "PRODUCCION", null, "DISPONIBLE", null))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Asigne la prenda");
        assertThat(resolve("APROBADA", "NO_DISPONIBLE", "PRODUCCION", null, "disponible", "tienda_fisica"))
                .isEqualTo(new GarmentStateRules.Target("APROBADA", "DISPONIBLE", "TIENDA_FISICA"));
    }

    @Test
    @DisplayName("Rechazar una prenda la deja no disponible")
    void rejectionForcesNotAvailable() {
        assertThat(resolve("EN_CALIDAD", "NO_DISPONIBLE", "PRODUCCION", "RECHAZADA", "DISPONIBLE", null).estadoComercial())
                .isEqualTo("NO_DISPONIBLE");
    }

    @Test
    @DisplayName("Ventas y reservas no se pueden marcar a mano")
    void salesCannotBeSetManually() {
        assertThatThrownBy(() -> resolve("APROBADA", "DISPONIBLE", "TIENDA_FISICA", null, "VENDIDA", null))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("módulo de ventas");
        assertThatThrownBy(() -> resolve("APROBADA", "DISPONIBLE", "BODEGA", null, "RESERVADA", null))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("Una prenda vendida solo puede pasar a entregada")
    void soldGarmentOnlyAllowsDelivery() {
        assertThat(resolve("APROBADA", "VENDIDA", "BODEGA", null, "ENTREGADA", null))
                .isEqualTo(new GarmentStateRules.Target("APROBADA", "ENTREGADA", "CLIENTE"));
        assertThat(resolve("APROBADA", "VENDIDA", "CLIENTE", null, null, null).estadoComercial())
                .isEqualTo("VENDIDA");
        assertThatThrownBy(() -> resolve("APROBADA", "VENDIDA", "CLIENTE", null, "DISPONIBLE", null))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("ya fue vendida");
        assertThatThrownBy(() -> resolve("APROBADA", "VENDIDA", "CLIENTE", null, null, "BODEGA"))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("Rechaza valores desconocidos")
    void rejectsUnknownValues() {
        assertThatThrownBy(() -> resolve("CREADA", "NO_DISPONIBLE", "PRODUCCION", "TERMINADA", null, null))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("estado de producción");
        assertThatThrownBy(() -> resolve("APROBADA", "NO_DISPONIBLE", "BODEGA", null, null, "CASA"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("ubicación");
    }

    @Test
    @DisplayName("Una prenda reservada por un pedido online no se cambia a mano")
    void reservedGarmentIsLocked() {
        assertThatThrownBy(() -> resolve("APROBADA", "RESERVADA", "BODEGA", null, "DISPONIBLE", null))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("reservada por un pedido online");
        assertThatThrownBy(() -> resolve("APROBADA", "RESERVADA", "BODEGA", null, null, "TIENDA_FISICA"))
                .isInstanceOf(BusinessException.class);
        assertThat(resolve("APROBADA", "RESERVADA", "BODEGA", null, null, null))
                .isEqualTo(new GarmentStateRules.Target("APROBADA", "RESERVADA", "BODEGA"));
    }
}
