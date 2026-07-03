package com.origincrow.catalogservice.service.impl;

import com.origincrow.catalogservice.dto.CollectionRequest;
import com.origincrow.catalogservice.dto.CollectionResponse;
import com.origincrow.catalogservice.entity.Collection;
import com.origincrow.catalogservice.exception.ResourceNotFoundException;
import com.origincrow.catalogservice.repository.CollectionRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CollectionServiceImplTest {

    @Mock
    private CollectionRepository collectionRepository;

    @InjectMocks
    private CollectionServiceImpl collectionService;

    @Test
    @DisplayName("Debe crear una colección correctamente")
    void createCollectionShouldSaveCollectionCorrectly() {
        CollectionRequest request = buildRequest();

        when(collectionRepository.save(any(Collection.class)))
                .thenAnswer(invocation -> {
                    Collection collection = invocation.getArgument(0);
                    collection.setId(1L);
                    return collection;
                });

        CollectionResponse response = collectionService.createCollection(request);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getNombre()).isEqualTo("Origen Cuervo 2026");
        assertThat(response.getDescripcion()).isEqualTo("Primera colección urbana premium");
        assertThat(response.getEstado()).isEqualTo("ACTIVA");
        assertThat(response.getFechaLanzamiento()).isNotNull();
        assertThat(response.getFechaCreacion()).isNotNull();
        assertThat(response.getLimiteUnidades()).isEqualTo(100);

        verify(collectionRepository).save(any(Collection.class));
    }

    @Test
    @DisplayName("Debe listar todas las colecciones")
    void getAllCollectionsShouldReturnCollections() {
        when(collectionRepository.findAll()).thenReturn(List.of(buildCollection()));

        List<CollectionResponse> response = collectionService.getAllCollections();

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getId()).isEqualTo(1L);
        assertThat(response.get(0).getNombre()).isEqualTo("Origen Cuervo 2026");
        assertThat(response.get(0).getLimiteUnidades()).isEqualTo(100);
        verify(collectionRepository).findAll();
    }

    @Test
    @DisplayName("Debe buscar una colección por ID")
    void getCollectionByIdShouldReturnCollection() {
        when(collectionRepository.findById(1L)).thenReturn(Optional.of(buildCollection()));

        CollectionResponse response = collectionService.getCollectionById(1L);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getLimiteUnidades()).isEqualTo(100);
        assertThat(response.getEstado()).isEqualTo("ACTIVA");

        verify(collectionRepository).findById(1L);
    }

    @Test
    @DisplayName("Debe lanzar excepción cuando la colección no existe")
    void getCollectionByIdShouldThrowExceptionWhenCollectionDoesNotExist() {
        when(collectionRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> collectionService.getCollectionById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Colección no encontrada");

        verify(collectionRepository).findById(99L);
    }

    private CollectionRequest buildRequest() {
        CollectionRequest request = new CollectionRequest();
        request.setNombre("Origen Cuervo 2026");
        request.setDescripcion("Primera colección urbana premium");
        request.setFechaLanzamiento(LocalDateTime.now());
        request.setLimiteUnidades(100);
        return request;
    }

    private Collection buildCollection() {
        Collection collection = new Collection();
        collection.setId(1L);
        collection.setNombre("Origen Cuervo 2026");
        collection.setDescripcion("Primera colección urbana premium");
        collection.setFechaLanzamiento(LocalDateTime.now());
        collection.setEstado("ACTIVA");
        collection.setLimiteUnidades(100);
        collection.setFechaCreacion(LocalDateTime.now());
        return collection;
    }
}