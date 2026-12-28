package com.origincrow.garmentservice.repository;

import com.origincrow.garmentservice.entity.GarmentUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Prueba las sentencias UPDATE condicionales contra una base de datos real (H2). */
@DataJpaTest
class GarmentUnitRepositoryTest {

    private static final List<String> ONLINE = List.of("BODEGA", "VENTA_ONLINE");

    @Autowired
    private GarmentUnitRepository repository;

    @Test
    @DisplayName("Solo la primera reserva de una prenda tiene éxito")
    void secondReservationUpdatesNothing() {
        Long id = repository.save(garment("DISPONIBLE", "BODEGA", 1)).getId();

        int first = repository.changeCommercialStateIf(id, "DISPONIBLE", "RESERVADA", ONLINE, LocalDateTime.now());
        int second = repository.changeCommercialStateIf(id, "DISPONIBLE", "RESERVADA", ONLINE, LocalDateTime.now());

        assertThat(first).isEqualTo(1);
        assertThat(second).isZero();
        assertThat(repository.findById(id).orElseThrow().getEstadoComercial()).isEqualTo("RESERVADA");
    }

    @Test
    @DisplayName("No reserva una prenda que está en la tienda física")
    void doesNotReserveOutsideOnlineLocations() {
        Long id = repository.save(garment("DISPONIBLE", "TIENDA_FISICA", 2)).getId();

        int updated = repository.changeCommercialStateIf(id, "DISPONIBLE", "RESERVADA", ONLINE, LocalDateTime.now());

        assertThat(updated).isZero();
        assertThat(repository.findById(id).orElseThrow().getEstadoComercial()).isEqualTo("DISPONIBLE");
    }

    private GarmentUnit garment(String estadoComercial, String ubicacion, int edicion) {
        GarmentUnit garmentUnit = new GarmentUnit();
        garmentUnit.setProductId(1L);
        garmentUnit.setCollectionId(1L);
        garmentUnit.setDesignId(1L);
        garmentUnit.setNumeroEdicion(edicion);
        garmentUnit.setTalla("M");
        garmentUnit.setColor("Negro");
        garmentUnit.setEstadoProduccion("APROBADA");
        garmentUnit.setEstadoComercial(estadoComercial);
        garmentUnit.setUbicacionActual(ubicacion);
        garmentUnit.setFechaCreacion(LocalDateTime.now());
        garmentUnit.setFechaActualizacion(LocalDateTime.now());
        return garmentUnit;
    }
}
