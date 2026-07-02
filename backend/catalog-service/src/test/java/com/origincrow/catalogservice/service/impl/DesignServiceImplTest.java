package com.origincrow.catalogservice.service.impl;

import com.origincrow.catalogservice.dto.DesignRequest;
import com.origincrow.catalogservice.dto.DesignResponse;
import com.origincrow.catalogservice.entity.Collection;
import com.origincrow.catalogservice.entity.Design;
import com.origincrow.catalogservice.exception.ResourceNotFoundException;
import com.origincrow.catalogservice.repository.CollectionRepository;
import com.origincrow.catalogservice.repository.DesignRepository;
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
class DesignServiceImplTest {

    @Mock
    private DesignRepository designRepository;

    @Mock
    private CollectionRepository collectionRepository;

    @InjectMocks
    private DesignServiceImpl designService;

    @Test
    @DisplayName("Debe crear un diseño correctamente")
    void createDesignShouldSaveDesignCorrectly() {
        DesignRequest request = buildRequest();
        Collection collection = buildCollection();

        when(collectionRepository.findById(1L)).thenReturn(Optional.of(collection));
        when(designRepository.save(any(Design.class)))
                .thenAnswer(invocation -> {
                    Design design = invocation.getArgument(0);
                    design.setId(1L);
                    return design;
                });

        DesignResponse response = designService.createDesign(request);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getNombre()).isEqualTo("Cuervo Vinotinto Premium");
        assertThat(response.getDescripcion()).isEqualTo("Diseño principal de Origin Crow");
        assertThat(response.getImagenUrl()).isEqualTo("https://storage.origincrow.com/designs/cuervo.png");
        assertThat(response.getColorPrincipal()).isEqualTo("Vinotinto");
        assertThat(response.getEstado()).isEqualTo("ACTIVO");
        assertThat(response.getCollectionId()).isEqualTo(1L);
        assertThat(response.getCollectionNombre()).isEqualTo("Origen Cuervo 2026");

        verify(collectionRepository).findById(1L);
        verify(designRepository).save(any(Design.class));
    }

    @Test
    @DisplayName("No debe crear diseño si la colección no existe")
    void createDesignShouldThrowExceptionWhenCollectionDoesNotExist() {
        DesignRequest request = buildRequest();

        when(collectionRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> designService.createDesign(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Colección no encontrada");

        verify(collectionRepository).findById(1L);
    }

    @Test
    @DisplayName("Debe listar todos los diseños")
    void getAllDesignsShouldReturnDesigns() {
        when(designRepository.findAll()).thenReturn(List.of(buildDesign()));

        List<DesignResponse> response = designService.getAllDesigns();

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getNombre()).isEqualTo("Cuervo Vinotinto Premium");

        verify(designRepository).findAll();
    }

    @Test
    @DisplayName("Debe buscar diseño por ID")
    void getDesignByIdShouldReturnDesign() {
        when(designRepository.findById(1L)).thenReturn(Optional.of(buildDesign()));

        DesignResponse response = designService.getDesignById(1L);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getEstado()).isEqualTo("ACTIVO");

        verify(designRepository).findById(1L);
    }

    @Test
    @DisplayName("Debe lanzar excepción cuando el diseño no existe")
    void getDesignByIdShouldThrowExceptionWhenDesignDoesNotExist() {
        when(designRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> designService.getDesignById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Diseño no encontrado");

        verify(designRepository).findById(99L);
    }

    @Test
    @DisplayName("Debe listar diseños por colección")
    void getDesignsByCollectionShouldReturnDesigns() {
        when(designRepository.findByCollection_Id(1L)).thenReturn(List.of(buildDesign()));

        List<DesignResponse> response = designService.getDesignsByCollection(1L);

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getCollectionId()).isEqualTo(1L);

        verify(designRepository).findByCollection_Id(1L);
    }

    private DesignRequest buildRequest() {
        DesignRequest request = new DesignRequest();
        request.setNombre("Cuervo Vinotinto Premium");
        request.setDescripcion("Diseño principal de Origin Crow");
        request.setImagenUrl("https://storage.origincrow.com/designs/cuervo.png");
        request.setColorPrincipal("Vinotinto");
        request.setCollectionId(1L);
        return request;
    }

    private Collection buildCollection() {
        Collection collection = new Collection();
        collection.setId(1L);
        collection.setNombre("Origen Cuervo 2026");
        collection.setDescripcion("Primera colección urbana premium");
        collection.setFechaLanzamiento(LocalDateTime.now());
        collection.setEstado("ACTIVA");
        collection.setFechaCreacion(LocalDateTime.now());
        return collection;
    }

    private Design buildDesign() {
        Design design = new Design();
        design.setId(1L);
        design.setNombre("Cuervo Vinotinto Premium");
        design.setDescripcion("Diseño principal de Origin Crow");
        design.setImagenUrl("https://storage.origincrow.com/designs/cuervo.png");
        design.setColorPrincipal("Vinotinto");
        design.setEstado("ACTIVO");
        design.setFechaCreacion(LocalDateTime.now());
        design.setCollection(buildCollection());
        return design;
    }
}