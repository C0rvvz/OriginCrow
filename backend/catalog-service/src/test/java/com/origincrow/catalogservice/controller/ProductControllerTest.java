package com.origincrow.catalogservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.origincrow.catalogservice.dto.ProductRequest;
import com.origincrow.catalogservice.dto.ProductResponse;
import com.origincrow.catalogservice.service.interfaces.ProductService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProductController.class)
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ProductService productService;

    @Test
    @DisplayName("POST /api/products debe crear un producto")
    void createProductShouldReturnProduct() throws Exception {
        ProductRequest request = buildRequest();

        when(productService.createProduct(any(ProductRequest.class)))
                .thenReturn(buildResponse());

        mockMvc.perform(post("/api/products")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nombre").value("Camiseta Oversize Cuervo Vinotinto"))
                .andExpect(jsonPath("$.categoria").value("Camiseta"))
                .andExpect(jsonPath("$.precio").value(120000))
                .andExpect(jsonPath("$.estado").value("ACTIVO"))
                .andExpect(jsonPath("$.collectionId").value(1))
                .andExpect(jsonPath("$.designId").value(1))
                .andExpect(jsonPath("$.limiteUnidades").value(50));

        Mockito.verify(productService).createProduct(any(ProductRequest.class));
    }

    @Test
    @DisplayName("GET /api/products debe listar productos")
    void getAllProductsShouldReturnProducts() throws Exception {
        when(productService.getAllProducts())
                .thenReturn(List.of(buildResponse()));

        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].nombre").value("Camiseta Oversize Cuervo Vinotinto"))
                .andExpect(jsonPath("$[0].estado").value("ACTIVO"))
                .andExpect(jsonPath("$[0].limiteUnidades").value(50));

        Mockito.verify(productService).getAllProducts();
    }

    @Test
    @DisplayName("GET /api/products/{id} debe retornar producto por ID")
    void getProductByIdShouldReturnProduct() throws Exception {
        when(productService.getProductById(1L))
                .thenReturn(buildResponse());

        mockMvc.perform(get("/api/products/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nombre").value("Camiseta Oversize Cuervo Vinotinto"))
                .andExpect(jsonPath("$.limiteUnidades").value(50));

        Mockito.verify(productService).getProductById(1L);
    }

    @Test
    @DisplayName("GET /api/products/collection/{collectionId} debe listar productos por colección")
    void getProductsByCollectionShouldReturnProducts() throws Exception {
        when(productService.getProductsByCollection(1L))
                .thenReturn(List.of(buildResponse()));

        mockMvc.perform(get("/api/products/collection/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].collectionId").value(1))
                .andExpect(jsonPath("$[0].collectionNombre").value("Origen Cuervo 2026"));

        Mockito.verify(productService).getProductsByCollection(1L);
    }

    @Test
    @DisplayName("GET /api/products/design/{designId} debe listar productos por diseño")
    void getProductsByDesignShouldReturnProducts() throws Exception {
        when(productService.getProductsByDesign(1L))
                .thenReturn(List.of(buildResponse()));

        mockMvc.perform(get("/api/products/design/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].designId").value(1))
                .andExpect(jsonPath("$[0].designNombre").value("Cuervo Vinotinto Premium"));

        Mockito.verify(productService).getProductsByDesign(1L);
    }

    @Test
    @DisplayName("GET /api/products/active debe listar productos activos")
    void getActiveProductsShouldReturnProducts() throws Exception {
        when(productService.getActiveProducts())
                .thenReturn(List.of(buildResponse()));

        mockMvc.perform(get("/api/products/active"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].estado").value("ACTIVO"))
                .andExpect(jsonPath("$[0].limiteUnidades").value(50));

        Mockito.verify(productService).getActiveProducts();
    }

    private ProductRequest buildRequest() {
        ProductRequest request = new ProductRequest();
        request.setNombre("Camiseta Oversize Cuervo Vinotinto");
        request.setDescripcion("Camiseta premium oversize de Origin Crow");
        request.setCategoria("Camiseta");
        request.setPrecio(BigDecimal.valueOf(120000));
        request.setCollectionId(1L);
        request.setDesignId(1L);
        request.setLimiteUnidades(50);
        return request;
    }

    private ProductResponse buildResponse() {
        return new ProductResponse(
                1L,
                "Camiseta Oversize Cuervo Vinotinto",
                "Camiseta premium oversize de Origin Crow",
                "Camiseta",
                new BigDecimal("120000"),
                "ACTIVO",
                LocalDateTime.now(),
                1L,
                "Origen Cuervo 2026",
                1L,
                "Cuervo Vinotinto Premium",
                50
        );
    }
}