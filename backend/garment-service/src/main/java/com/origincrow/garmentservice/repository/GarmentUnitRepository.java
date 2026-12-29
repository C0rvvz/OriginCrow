package com.origincrow.garmentservice.repository;

import com.origincrow.garmentservice.entity.GarmentUnit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface GarmentUnitRepository extends JpaRepository<GarmentUnit, Long> {

    List<GarmentUnit> findByProductId(Long productId);

    List<GarmentUnit> findByCollectionId(Long collectionId);

    List<GarmentUnit> findByProductionBatchId(Long productionBatchId);

    List<GarmentUnit> findByDesignId(Long designId);

    List<GarmentUnit> findByEstadoProduccion(String estadoProduccion);

    List<GarmentUnit> findByEstadoComercial(String estadoComercial);

    List<GarmentUnit> findByUbicacionActual(String ubicacionActual);

    /** Prendas que se pueden comprar ya en la tienda online (stock público). */
    List<GarmentUnit> findByEstadoComercialAndEstadoProduccionAndUbicacionActualInOrderByNumeroEdicionAsc(
            String estadoComercial,
            String estadoProduccion,
            Collection<String> ubicaciones
    );

    boolean existsByCollectionIdAndNumeroEdicion(Long collectionId, Integer numeroEdicion);

    /**
     * Marca la prenda como VENDIDA solo si sigue DISPONIBLE y está en una ubicación permitida.
     * Es una sola sentencia UPDATE en la base de datos, así que dos ventas simultáneas
     * de la misma prenda no pueden tener éxito las dos: la segunda actualiza 0 filas.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update GarmentUnit g
               set g.estadoComercial = 'VENDIDA',
                   g.fechaActualizacion = :fecha
             where g.id = :id
               and g.estadoComercial = 'DISPONIBLE'
               and g.ubicacionActual in :ubicacionesPermitidas
            """)
    int markAsSoldIfAvailable(
            @Param("id") Long id,
            @Param("ubicacionesPermitidas") Collection<String> ubicacionesPermitidas,
            @Param("fecha") LocalDateTime fecha
    );

    /**
     * Cambia el estado comercial solo si la prenda sigue en el estado esperado y en una
     * ubicación permitida. Igual que markAsSoldIfAvailable, es un único UPDATE: si dos
     * pedidos intentan reservar la misma prenda a la vez, solo uno lo logra.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update GarmentUnit g
               set g.estadoComercial = :estadoNuevo,
                   g.fechaActualizacion = :fecha
             where g.id = :id
               and g.estadoComercial = :estadoActual
               and g.ubicacionActual in :ubicacionesPermitidas
            """)
    int changeCommercialStateIf(
            @Param("id") Long id,
            @Param("estadoActual") String estadoActual,
            @Param("estadoNuevo") String estadoNuevo,
            @Param("ubicacionesPermitidas") Collection<String> ubicacionesPermitidas,
            @Param("fecha") LocalDateTime fecha
    );
}
