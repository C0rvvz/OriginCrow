package com.origincrow.productionservice.service.impl;

import com.origincrow.productionservice.dto.*;
import com.origincrow.productionservice.entity.ProductionBatch;
import com.origincrow.productionservice.entity.ProductionBatchItem;
import com.origincrow.productionservice.exception.BusinessException;
import com.origincrow.productionservice.exception.ResourceNotFoundException;
import com.origincrow.productionservice.repository.ProductionBatchRepository;
import com.origincrow.productionservice.service.interfaces.ProductionBatchService;
import lombok.RequiredArgsConstructor;
import com.origincrow.productionservice.client.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductionBatchServiceImpl implements ProductionBatchService {

    private final ProductionBatchRepository productionBatchRepository;
    private final CatalogClient catalogClient;
    private final GarmentClient garmentClient;

    @Override
    public ProductionBatchResponse createProductionBatch(ProductionBatchRequest request) {
        validateRequest(request);

        CollectionClientResponse collection = catalogClient.getCollection(request.getCollectionId());
        ProductClientResponse product = catalogClient.getProduct(request.getProductId());

        validateCollectionLimit(collection);
        validateProductLimit(product);
        validateProductBelongsToCollectionAndDesign(product, request);

        List<GarmentUnitClientResponse> existingGarmentsByCollection =
            garmentClient.getGarmentsByCollection(request.getCollectionId());

        List<GarmentUnitClientResponse> existingGarmentsByProduct =
                garmentClient.getGarmentsByProduct(request.getProductId());

        int prendasExistentesEnColeccion = existingGarmentsByCollection.size();
        int prendasExistentesEnProducto = existingGarmentsByProduct.size();
        int cantidadSolicitada = calculateCantidadTotal(request);

        validateCollectionCapacity(
                prendasExistentesEnColeccion,
                cantidadSolicitada,
                collection.limiteUnidades()
        );

        validateProductCapacity(
                prendasExistentesEnProducto,
                cantidadSolicitada,
                product.limiteUnidades()
        );

        LocalDateTime now = LocalDateTime.now(ZoneId.systemDefault());

        ProductionBatch productionBatch = ProductionBatch.builder()
                .productId(request.getProductId())
                .collectionId(request.getCollectionId())
                .designId(request.getDesignId())
                .cantidadTotal(cantidadSolicitada)
                .estado("CREADO")
                .responsable(request.getResponsable())
                .observaciones(request.getObservaciones())
                .fechaCreacion(now)
                .fechaActualizacion(now)
                .build();

        List<ProductionBatchItem> items = request.getItems().stream()
                .map(itemRequest -> ProductionBatchItem.builder()
                        .talla(itemRequest.getTalla())
                        .color(itemRequest.getColor())
                        .cantidad(itemRequest.getCantidad())
                        .productionBatch(productionBatch)
                        .build())
                .toList();

        productionBatch.getItems().addAll(items);

        ProductionBatch savedBatch = productionBatchRepository.save(productionBatch);

        generateGarmentUnits(savedBatch, prendasExistentesEnColeccion);

        return mapToResponse(savedBatch);
    }

    @Override
    @Transactional(readOnly = true) // los ítems del lote se cargan bajo demanda
    public List<ProductionBatchResponse> getAllProductionBatches() {
        return productionBatchRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProductionBatchResponse getProductionBatchById(Long id) {
        ProductionBatch productionBatch = productionBatchRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Lote de producción no encontrado"));

        return mapToResponse(productionBatch);
    }

    @Override
    @Transactional(readOnly = true) // los ítems del lote se cargan bajo demanda
    public List<ProductionBatchResponse> getProductionBatchesByCollectionId(Long collectionId) {
        return productionBatchRepository.findByCollectionId(collectionId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true) // los ítems del lote se cargan bajo demanda
    public List<ProductionBatchResponse> getProductionBatchesByEstado(String estado) {
        return productionBatchRepository.findByEstado(estado)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private void validateRequest(ProductionBatchRequest request) {
        if (request.getProductId() == null) {
            throw new BusinessException("El producto es obligatorio");
        }

        if (request.getCollectionId() == null) {
            throw new BusinessException("La colección es obligatoria");
        }

        if (request.getDesignId() == null) {
            throw new BusinessException("El diseño es obligatorio");
        }

        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new BusinessException("El lote debe tener al menos una talla, color y cantidad");
        }

        for (ProductionBatchItemRequest item : request.getItems()) {
            if (item.getTalla() == null || item.getTalla().isBlank()) {
                throw new BusinessException("La talla es obligatoria");
            }

            if (item.getColor() == null || item.getColor().isBlank()) {
                throw new BusinessException("El color es obligatorio");
            }

            if (item.getCantidad() == null || item.getCantidad() <= 0) {
                throw new BusinessException("La cantidad debe ser mayor a cero");
            }
        }
    }

    private void validateCollectionLimit(CollectionClientResponse collection) {
        if (collection == null || collection.limiteUnidades() == null || collection.limiteUnidades() <= 0) {
            throw new BusinessException("La colección no tiene un límite de unidades válido");
        }
    }

    private void validateProductLimit(ProductClientResponse product) {
        if (product == null || product.limiteUnidades() == null || product.limiteUnidades() <= 0) {
            throw new BusinessException("El producto no tiene un límite de unidades válido");
        }
    }

    private void validateProductBelongsToCollectionAndDesign(
            ProductClientResponse product,
            ProductionBatchRequest request
    ) {
        if (!product.collectionId().equals(request.getCollectionId())) {
            throw new BusinessException("El producto no pertenece a la colección indicada");
        }

        if (!product.designId().equals(request.getDesignId())) {
            throw new BusinessException("El producto no pertenece al diseño indicado");
        }
    }

    private void validateCollectionCapacity(
            int prendasExistentesEnColeccion,
            int cantidadSolicitada,
            int limiteColeccion
    ) {
        if (prendasExistentesEnColeccion + cantidadSolicitada > limiteColeccion) {
            throw new BusinessException(
                    "No se puede crear el lote porque supera el límite de unidades de la colección"
            );
        }
    }

    private void validateProductCapacity(
            int prendasExistentesEnProducto,
            int cantidadSolicitada,
            int limiteProducto
    ) {
        if (prendasExistentesEnProducto + cantidadSolicitada > limiteProducto) {
            throw new BusinessException(
                    "No se puede crear el lote porque supera el límite de unidades del producto"
            );
        }
    }

    private int calculateCantidadTotal(ProductionBatchRequest request) {
        return request.getItems()
                .stream()
                .mapToInt(ProductionBatchItemRequest::getCantidad)
                .sum();
    }

    private void generateGarmentUnits(ProductionBatch productionBatch, int prendasExistentesEnColeccion) {
        int numeroEdicion = prendasExistentesEnColeccion + 1;

        for (ProductionBatchItem item : productionBatch.getItems()) {
            for (int i = 0; i < item.getCantidad(); i++) {
                GarmentUnitClientRequest garmentRequest = new GarmentUnitClientRequest(
                        productionBatch.getProductId(),
                        productionBatch.getCollectionId(),
                        productionBatch.getDesignId(),
                        item.getTalla(),
                        item.getColor(),
                        numeroEdicion,
                        "PRODUCCION",
                        productionBatch.getId()
                );

                garmentClient.createGarmentUnit(garmentRequest);

                numeroEdicion++;
            }
        }
    }

    private ProductionBatchResponse mapToResponse(ProductionBatch productionBatch) {
        List<ProductionBatchItemResponse> itemResponses = productionBatch.getItems()
                .stream()
                .map(item -> ProductionBatchItemResponse.builder()
                        .id(item.getId())
                        .talla(item.getTalla())
                        .color(item.getColor())
                        .cantidad(item.getCantidad())
                        .build())
                .toList();

        return ProductionBatchResponse.builder()
                .id(productionBatch.getId())
                .productId(productionBatch.getProductId())
                .collectionId(productionBatch.getCollectionId())
                .designId(productionBatch.getDesignId())
                .cantidadTotal(productionBatch.getCantidadTotal())
                .estado(productionBatch.getEstado())
                .responsable(productionBatch.getResponsable())
                .observaciones(productionBatch.getObservaciones())
                .fechaCreacion(productionBatch.getFechaCreacion())
                .fechaActualizacion(productionBatch.getFechaActualizacion())
                .items(itemResponses)
                .build();
    }
}