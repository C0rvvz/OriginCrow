package com.origincrow.productionservice.service.impl;

import com.origincrow.productionservice.client.*;
import com.origincrow.productionservice.dto.*;
import com.origincrow.productionservice.entity.ProductionBatch;
import com.origincrow.productionservice.entity.ProductionBatchItem;
import com.origincrow.productionservice.exception.BusinessException;
import com.origincrow.productionservice.exception.ResourceNotFoundException;
import com.origincrow.productionservice.repository.ProductionBatchRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductionBatchServiceImplTest {

    @Mock
    private ProductionBatchRepository productionBatchRepository;

    @Mock
    private CatalogClient catalogClient;

    @Mock
    private GarmentClient garmentClient;

    @InjectMocks
    private ProductionBatchServiceImpl productionBatchService;

    @Test
    @DisplayName("Debe crear lote y generar prendas si no supera límites")
    void createProductionBatchShouldCreateBatchAndGarments() {
        ProductionBatchRequest request = buildRequest(3, 2);

        when(catalogClient.getCollection(14L))
                .thenReturn(new CollectionClientResponse(14L, "Colección Prueba", 10));

        when(catalogClient.getProduct(11L))
                .thenReturn(new ProductClientResponse(11L, "Camiseta Oversize Negra", 5, 14L, 14L));

        when(garmentClient.getGarmentsByCollection(14L)).thenReturn(List.of());
        when(garmentClient.getGarmentsByProduct(11L)).thenReturn(List.of());

        when(productionBatchRepository.save(any(ProductionBatch.class)))
                .thenAnswer(invocation -> {
                    ProductionBatch batch = invocation.getArgument(0);
                    batch.setId(1L);

                    if (!batch.getItems().isEmpty()) {
                        batch.getItems().get(0).setId(1L);
                    }

                    if (batch.getItems().size() > 1) {
                        batch.getItems().get(1).setId(2L);
                    }

                    return batch;
                });

        ProductionBatchResponse response = productionBatchService.createProductionBatch(request);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getProductId()).isEqualTo(11L);
        assertThat(response.getCollectionId()).isEqualTo(14L);
        assertThat(response.getDesignId()).isEqualTo(14L);
        assertThat(response.getCantidadTotal()).isEqualTo(5);
        assertThat(response.getEstado()).isEqualTo("CREADO");
        assertThat(response.getItems()).hasSize(2);

        verify(productionBatchRepository).save(any(ProductionBatch.class));
        verify(garmentClient, times(5)).createGarmentUnit(any(GarmentUnitClientRequest.class));
    }

    @Test
    @DisplayName("No debe crear lote si supera límite del producto")
    void createProductionBatchShouldThrowWhenProductLimitIsExceeded() {
        ProductionBatchRequest request = buildRequest(1, 0);

        when(catalogClient.getCollection(14L))
                .thenReturn(new CollectionClientResponse(14L, "Colección Prueba", 10));

        when(catalogClient.getProduct(11L))
                .thenReturn(new ProductClientResponse(11L, "Camiseta Oversize Negra", 5, 14L, 14L));

        when(garmentClient.getGarmentsByCollection(14L)).thenReturn(List.of());
        when(garmentClient.getGarmentsByProduct(11L)).thenReturn(List.of(
                garment(1L),
                garment(2L),
                garment(3L),
                garment(4L),
                garment(5L)
        ));

        assertThatThrownBy(() -> productionBatchService.createProductionBatch(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("No se puede crear el lote porque supera el límite de unidades del producto");

        verify(productionBatchRepository, never()).save(any(ProductionBatch.class));
        verify(garmentClient, never()).createGarmentUnit(any(GarmentUnitClientRequest.class));
    }

    @Test
    @DisplayName("No debe crear lote si supera límite de colección")
    void createProductionBatchShouldThrowWhenCollectionLimitIsExceeded() {
        ProductionBatchRequest request = buildRequest(1, 0);

        when(catalogClient.getCollection(14L))
                .thenReturn(new CollectionClientResponse(14L, "Colección Prueba", 10));

        when(catalogClient.getProduct(11L))
                .thenReturn(new ProductClientResponse(11L, "Camiseta Oversize Negra", 5, 14L, 14L));

        when(garmentClient.getGarmentsByCollection(14L)).thenReturn(List.of(
                garment(1L),
                garment(2L),
                garment(3L),
                garment(4L),
                garment(5L),
                garment(6L),
                garment(7L),
                garment(8L),
                garment(9L),
                garment(10L)
        ));

        when(garmentClient.getGarmentsByProduct(11L)).thenReturn(List.of());

        assertThatThrownBy(() -> productionBatchService.createProductionBatch(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("No se puede crear el lote porque supera el límite de unidades de la colección");

        verify(productionBatchRepository, never()).save(any(ProductionBatch.class));
        verify(garmentClient, never()).createGarmentUnit(any(GarmentUnitClientRequest.class));
    }

    @Test
    @DisplayName("No debe crear lote si el producto no pertenece a la colección")
    void createProductionBatchShouldThrowWhenProductDoesNotBelongToCollection() {
        ProductionBatchRequest request = buildRequest(1, 0);

        when(catalogClient.getCollection(14L))
                .thenReturn(new CollectionClientResponse(14L, "Colección Prueba", 10));

        when(catalogClient.getProduct(11L))
                .thenReturn(new ProductClientResponse(11L, "Camiseta Oversize Negra", 5, 99L, 14L));

        assertThatThrownBy(() -> productionBatchService.createProductionBatch(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("El producto no pertenece a la colección indicada");

        verify(productionBatchRepository, never()).save(any(ProductionBatch.class));
    }

    @Test
    @DisplayName("No debe crear lote si el producto no pertenece al diseño")
    void createProductionBatchShouldThrowWhenProductDoesNotBelongToDesign() {
        ProductionBatchRequest request = buildRequest(1, 0);

        when(catalogClient.getCollection(14L))
                .thenReturn(new CollectionClientResponse(14L, "Colección Prueba", 10));

        when(catalogClient.getProduct(11L))
                .thenReturn(new ProductClientResponse(11L, "Camiseta Oversize Negra", 5, 14L, 99L));

        assertThatThrownBy(() -> productionBatchService.createProductionBatch(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("El producto no pertenece al diseño indicado");

        verify(productionBatchRepository, never()).save(any(ProductionBatch.class));
    }

    @Test
    @DisplayName("No debe crear lote si falta producto")
    void createProductionBatchShouldThrowWhenProductIsMissing() {
        ProductionBatchRequest request = buildRequest(1, 0);
        request.setProductId(null);

        assertThatThrownBy(() -> productionBatchService.createProductionBatch(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("El producto es obligatorio");

        verify(productionBatchRepository, never()).save(any(ProductionBatch.class));
    }

    @Test
    @DisplayName("No debe crear lote si no tiene items")
    void createProductionBatchShouldThrowWhenItemsAreMissing() {
        ProductionBatchRequest request = buildRequest(1, 0);
        request.setItems(List.of());

        assertThatThrownBy(() -> productionBatchService.createProductionBatch(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("El lote debe tener al menos una talla, color y cantidad");

        verify(productionBatchRepository, never()).save(any(ProductionBatch.class));
    }

    @Test
    @DisplayName("Debe retornar lote por ID")
    void getProductionBatchByIdShouldReturnBatch() {
        ProductionBatch batch = buildBatch();

        when(productionBatchRepository.findById(1L)).thenReturn(Optional.of(batch));

        ProductionBatchResponse response = productionBatchService.getProductionBatchById(1L);

        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getEstado()).isEqualTo("CREADO");

        verify(productionBatchRepository).findById(1L);
    }

    @Test
    @DisplayName("Debe lanzar excepción si el lote no existe")
    void getProductionBatchByIdShouldThrowWhenBatchDoesNotExist() {
        when(productionBatchRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productionBatchService.getProductionBatchById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Lote de producción no encontrado");

        verify(productionBatchRepository).findById(99L);
    }

    @Test
    @DisplayName("Debe listar todos los lotes")
    void getAllProductionBatchesShouldReturnBatches() {
        when(productionBatchRepository.findAll()).thenReturn(List.of(buildBatch()));

        List<ProductionBatchResponse> response = productionBatchService.getAllProductionBatches();

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getCantidadTotal()).isEqualTo(5);

        verify(productionBatchRepository).findAll();
    }

    @Test
    @DisplayName("Debe listar lotes por colección")
    void getProductionBatchesByCollectionIdShouldReturnBatches() {
        when(productionBatchRepository.findByCollectionId(14L)).thenReturn(List.of(buildBatch()));

        List<ProductionBatchResponse> response = productionBatchService.getProductionBatchesByCollectionId(14L);

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getCollectionId()).isEqualTo(14L);

        verify(productionBatchRepository).findByCollectionId(14L);
    }

    @Test
    @DisplayName("Debe listar lotes por estado")
    void getProductionBatchesByEstadoShouldReturnBatches() {
        when(productionBatchRepository.findByEstado("CREADO")).thenReturn(List.of(buildBatch()));

        List<ProductionBatchResponse> response = productionBatchService.getProductionBatchesByEstado("CREADO");

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getEstado()).isEqualTo("CREADO");

        verify(productionBatchRepository).findByEstado("CREADO");
    }

    private ProductionBatchRequest buildRequest(int cantidadM, int cantidadL) {
        List<ProductionBatchItemRequest> items = new ArrayList<>();

        items.add(ProductionBatchItemRequest.builder()
                .talla("M")
                .color("Negro")
                .cantidad(cantidadM)
                .build());

        if (cantidadL > 0) {
            items.add(ProductionBatchItemRequest.builder()
                    .talla("L")
                    .color("Negro")
                    .cantidad(cantidadL)
                    .build());
        }

        return ProductionBatchRequest.builder()
                .productId(11L)
                .collectionId(14L)
                .designId(14L)
                .responsable("Operario de producción")
                .observaciones("Lote dentro del límite por producto")
                .items(items)
                .build();
    }

    private ProductionBatch buildBatch() {
        ProductionBatch batch = ProductionBatch.builder()
                .id(1L)
                .productId(11L)
                .collectionId(14L)
                .designId(14L)
                .cantidadTotal(5)
                .estado("CREADO")
                .responsable("Operario de producción")
                .observaciones("Lote dentro del límite por producto")
                .items(new ArrayList<>())
                .build();

        ProductionBatchItem item = ProductionBatchItem.builder()
                .id(1L)
                .talla("M")
                .color("Negro")
                .cantidad(5)
                .productionBatch(batch)
                .build();

        batch.getItems().add(item);

        return batch;
    }

    private GarmentUnitClientResponse garment(Long id) {
        return new GarmentUnitClientResponse(
                id,
                11L,
                14L,
                14L,
                "M",
                "Negro",
                id.intValue()
        );
    }
}