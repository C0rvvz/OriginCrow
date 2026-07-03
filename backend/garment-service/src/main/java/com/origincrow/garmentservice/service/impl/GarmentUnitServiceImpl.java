package com.origincrow.garmentservice.service.impl;

import com.origincrow.garmentservice.dto.GarmentUnitRequest;
import com.origincrow.garmentservice.dto.GarmentUnitResponse;
import com.origincrow.garmentservice.dto.GarmentUnitUpdateRequest;
import com.origincrow.garmentservice.entity.GarmentUnit;
import com.origincrow.garmentservice.exception.BusinessException;
import com.origincrow.garmentservice.exception.ResourceNotFoundException;
import com.origincrow.garmentservice.repository.GarmentUnitRepository;
import com.origincrow.garmentservice.service.interfaces.GarmentUnitService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

@Service
@RequiredArgsConstructor
public class GarmentUnitServiceImpl implements GarmentUnitService {

    private final GarmentUnitRepository garmentUnitRepository;

    @Override
    public GarmentUnitResponse createGarmentUnit(GarmentUnitRequest request) {
        validateCreateRequest(request);

        if (garmentUnitRepository.existsByCollectionIdAndNumeroEdicion(
                request.getCollectionId(),
                request.getNumeroEdicion()
        )) {
            throw new BusinessException("Ya existe una prenda con ese número de edición en la colección");
        }

        LocalDateTime now = LocalDateTime.now(ZoneId.systemDefault());

        String ubicacionInicial = request.getUbicacionActual();

        if (ubicacionInicial == null || ubicacionInicial.isBlank()) {
            ubicacionInicial = "PRODUCCION";
        }

        GarmentUnit garmentUnit = new GarmentUnit();

        garmentUnit.setProductId(request.getProductId());
        garmentUnit.setCollectionId(request.getCollectionId());
        garmentUnit.setDesignId(request.getDesignId());
        garmentUnit.setProductionBatchId(request.getProductionBatchId());
        garmentUnit.setNumeroEdicion(request.getNumeroEdicion());
        garmentUnit.setTalla(request.getTalla());
        garmentUnit.setColor(request.getColor());
        garmentUnit.setUbicacionActual(ubicacionInicial);
        garmentUnit.setEstadoProduccion("CREADA");
        garmentUnit.setEstadoComercial("NO_DISPONIBLE");
        garmentUnit.setFechaCreacion(now);
        garmentUnit.setFechaActualizacion(now);

        GarmentUnit savedGarmentUnit = garmentUnitRepository.save(garmentUnit);

        return mapToResponse(savedGarmentUnit);
    }

    @Override
    public List<GarmentUnitResponse> getAllGarmentUnits() {
        return garmentUnitRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public GarmentUnitResponse getGarmentUnitById(Long id) {
        GarmentUnit garmentUnit = garmentUnitRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Prenda no encontrada"));

        return mapToResponse(garmentUnit);
    }

    @Override
    public List<GarmentUnitResponse> getGarmentUnitsByProduct(Long productId) {
        return garmentUnitRepository.findByProductId(productId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public List<GarmentUnitResponse> getGarmentUnitsByCollection(Long collectionId) {
        return garmentUnitRepository.findByCollectionId(collectionId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public List<GarmentUnitResponse> getGarmentUnitsByDesign(Long designId) {
        return garmentUnitRepository.findByDesignId(designId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public List<GarmentUnitResponse> getGarmentUnitsByProductionBatchId(Long productionBatchId) {
        return garmentUnitRepository.findByProductionBatchId(productionBatchId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public List<GarmentUnitResponse> getGarmentUnitsByEstadoComercial(String estadoComercial) {
        return garmentUnitRepository.findByEstadoComercial(estadoComercial)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public List<GarmentUnitResponse> getGarmentUnitsByEstadoProduccion(String estadoProduccion) {
        return garmentUnitRepository.findByEstadoProduccion(estadoProduccion)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public GarmentUnitResponse updateGarmentUnitStatus(Long id, GarmentUnitUpdateRequest request) {
        GarmentUnit garmentUnit = garmentUnitRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Prenda no encontrada"));

        if (request.getEstadoProduccion() != null && !request.getEstadoProduccion().isBlank()) {
            garmentUnit.setEstadoProduccion(request.getEstadoProduccion());
        }

        if (request.getEstadoComercial() != null && !request.getEstadoComercial().isBlank()) {
            garmentUnit.setEstadoComercial(request.getEstadoComercial());
        }

        if (request.getUbicacionActual() != null && !request.getUbicacionActual().isBlank()) {
            garmentUnit.setUbicacionActual(request.getUbicacionActual());
        }

        garmentUnit.setFechaActualizacion(LocalDateTime.now(ZoneId.systemDefault()));

        GarmentUnit updatedGarmentUnit = garmentUnitRepository.save(garmentUnit);

        return mapToResponse(updatedGarmentUnit);
    }

    private void validateCreateRequest(GarmentUnitRequest request) {
        if (request.getProductId() == null) {
            throw new BusinessException("El producto es obligatorio");
        }

        if (request.getCollectionId() == null) {
            throw new BusinessException("La colección es obligatoria");
        }

        if (request.getDesignId() == null) {
            throw new BusinessException("El diseño es obligatorio");
        }

        if (request.getNumeroEdicion() == null || request.getNumeroEdicion() <= 0) {
            throw new BusinessException("El número de edición debe ser mayor a cero");
        }

        if (request.getTalla() == null || request.getTalla().isBlank()) {
            throw new BusinessException("La talla es obligatoria");
        }

        if (request.getColor() == null || request.getColor().isBlank()) {
            throw new BusinessException("El color es obligatorio");
        }
    }

    private GarmentUnitResponse mapToResponse(GarmentUnit garmentUnit) {
        return new GarmentUnitResponse(
                garmentUnit.getId(),
                garmentUnit.getProductId(),
                garmentUnit.getCollectionId(),
                garmentUnit.getProductionBatchId(),
                garmentUnit.getDesignId(),
                garmentUnit.getNumeroEdicion(),
                garmentUnit.getTalla(),
                garmentUnit.getColor(),
                garmentUnit.getEstadoProduccion(),
                garmentUnit.getEstadoComercial(),
                garmentUnit.getUbicacionActual(),
                garmentUnit.getFechaCreacion(),
                garmentUnit.getFechaActualizacion()
        );
    }
}