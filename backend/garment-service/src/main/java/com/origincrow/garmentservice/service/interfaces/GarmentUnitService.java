package com.origincrow.garmentservice.service.interfaces;

import com.origincrow.garmentservice.dto.GarmentUnitRequest;
import com.origincrow.garmentservice.dto.GarmentUnitResponse;
import com.origincrow.garmentservice.dto.GarmentUnitUpdateRequest;

import java.util.List;

public interface GarmentUnitService {

    GarmentUnitResponse createGarmentUnit(GarmentUnitRequest request);

    List<GarmentUnitResponse> getAllGarmentUnits();

    List<GarmentUnitResponse> getGarmentUnitsByProductionBatchId(Long productionBatchId);

    GarmentUnitResponse getGarmentUnitById(Long id);

    List<GarmentUnitResponse> getGarmentUnitsByProduct(Long productId);

    List<GarmentUnitResponse> getGarmentUnitsByCollection(Long collectionId);

    List<GarmentUnitResponse> getGarmentUnitsByDesign(Long designId);

    List<GarmentUnitResponse> getGarmentUnitsByEstadoComercial(String estadoComercial);

    List<GarmentUnitResponse> getGarmentUnitsByEstadoProduccion(String estadoProduccion);

    GarmentUnitResponse updateGarmentUnitStatus(Long id, GarmentUnitUpdateRequest request);

    GarmentUnitResponse markAsSold(Long id, String canalVenta);

    GarmentUnitResponse releaseSale(Long id, String canalVenta);
}