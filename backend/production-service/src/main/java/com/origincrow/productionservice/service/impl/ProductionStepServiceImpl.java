package com.origincrow.productionservice.service.impl;

import com.origincrow.productionservice.dto.ProductionStepRequest;
import com.origincrow.productionservice.dto.ProductionStepResponse;
import com.origincrow.productionservice.dto.ProductionStepUpdateRequest;
import com.origincrow.productionservice.entity.ProductionStep;
import com.origincrow.productionservice.exception.BusinessException;
import com.origincrow.productionservice.exception.ResourceNotFoundException;
import com.origincrow.productionservice.repository.ProductionStepRepository;
import com.origincrow.productionservice.service.interfaces.ProductionStepService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductionStepServiceImpl implements ProductionStepService {

    private final ProductionStepRepository productionStepRepository;

    @Override
    public ProductionStepResponse createProductionStep(ProductionStepRequest request) {

        if (productionStepRepository
                .findByGarmentUnitIdAndNombrePaso(request.getGarmentUnitId(), request.getNombrePaso())
                .isPresent()) {
            throw new BusinessException("La prenda ya tiene registrado ese paso de producción");
        }

        ProductionStep productionStep = new ProductionStep();

        productionStep.setGarmentUnitId(request.getGarmentUnitId());
        productionStep.setNombrePaso(request.getNombrePaso());
        productionStep.setEstado("PENDIENTE");
        productionStep.setObservacion(request.getObservacion());
        productionStep.setResponsableId(request.getResponsableId());
        productionStep.setFechaCreacion(LocalDateTime.now());
        productionStep.setFechaCompletado(null);
        productionStep.setObligatorio(request.getObligatorio() == null || request.getObligatorio());

        ProductionStep savedProductionStep = productionStepRepository.save(productionStep);

        return mapToResponse(savedProductionStep);
    }

    @Override
    public List<ProductionStepResponse> getAllProductionSteps() {

        return productionStepRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public ProductionStepResponse getProductionStepById(Long id) {

        ProductionStep productionStep = productionStepRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Paso de producción no encontrado"));

        return mapToResponse(productionStep);
    }

    @Override
    public List<ProductionStepResponse> getProductionStepsByGarmentUnit(Long garmentUnitId) {

        return productionStepRepository.findByGarmentUnitId(garmentUnitId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public List<ProductionStepResponse> getProductionStepsByEstado(String estado) {

        return productionStepRepository.findByEstado(estado)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public ProductionStepResponse updateProductionStep(Long id, ProductionStepUpdateRequest request) {

        ProductionStep productionStep = productionStepRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Paso de producción no encontrado"));

        if (request.getEstado() != null && !request.getEstado().isBlank()) {
            productionStep.setEstado(request.getEstado());
        }

        if (request.getObservacion() != null && !request.getObservacion().isBlank()) {
            productionStep.setObservacion(request.getObservacion());
        }

        if (request.getResponsableId() != null) {
            productionStep.setResponsableId(request.getResponsableId());
        }

        if ("COMPLETADO".equals(productionStep.getEstado()) && productionStep.getFechaCompletado() == null) {
            productionStep.setFechaCompletado(LocalDateTime.now());
        }

        ProductionStep updatedProductionStep = productionStepRepository.save(productionStep);

        return mapToResponse(updatedProductionStep);
    }

    @Override
    public ProductionStepResponse completeProductionStep(Long id, ProductionStepUpdateRequest request) {

        ProductionStep productionStep = productionStepRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Paso de producción no encontrado"));

        productionStep.setEstado("COMPLETADO");
        productionStep.setFechaCompletado(LocalDateTime.now());

        if (request.getObservacion() != null && !request.getObservacion().isBlank()) {
            productionStep.setObservacion(request.getObservacion());
        }

        if (request.getResponsableId() != null) {
            productionStep.setResponsableId(request.getResponsableId());
        }

        ProductionStep completedProductionStep = productionStepRepository.save(productionStep);

        return mapToResponse(completedProductionStep);
    }

    private ProductionStepResponse mapToResponse(ProductionStep productionStep) {

        return new ProductionStepResponse(
                productionStep.getId(),
                productionStep.getGarmentUnitId(),
                productionStep.getNombrePaso(),
                productionStep.getEstado(),
                productionStep.getObservacion(),
                productionStep.getResponsableId(),
                productionStep.getFechaCreacion(),
                productionStep.getFechaCompletado(),
                productionStep.isRequired()
        );
    }
}