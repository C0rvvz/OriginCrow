package com.origincrow.inventoryservice.repository;

import com.origincrow.inventoryservice.entity.InventoryMovement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InventoryMovementRepository extends JpaRepository<InventoryMovement, Long> {

    List<InventoryMovement> findByGarmentUnitId(Long garmentUnitId);

    List<InventoryMovement> findByTipoMovimiento(String tipoMovimiento);

    List<InventoryMovement> findByUbicacionDestino(String ubicacionDestino);

    List<InventoryMovement> findByEstadoInventario(String estadoInventario);

    List<InventoryMovement> findByResponsableId(Long responsableId);
}