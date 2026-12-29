package com.origincrow.catalogservice.service.impl;

import com.origincrow.catalogservice.dto.ProductRequest;
import com.origincrow.catalogservice.dto.ProductResponse;
import com.origincrow.catalogservice.dto.ProductStoreUpdateRequest;
import com.origincrow.catalogservice.entity.Collection;
import com.origincrow.catalogservice.entity.Design;
import com.origincrow.catalogservice.entity.Product;
import com.origincrow.catalogservice.exception.BusinessException;
import com.origincrow.catalogservice.exception.ResourceNotFoundException;
import com.origincrow.catalogservice.repository.CollectionRepository;
import com.origincrow.catalogservice.repository.DesignRepository;
import com.origincrow.catalogservice.repository.ProductRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceImplTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CollectionRepository collectionRepository;

    @Mock
    private DesignRepository designRepository;

    @InjectMocks
    private ProductServiceImpl productService;

    @Test
    @DisplayName("Debe crear un producto correctamente")
    void createProductShouldSaveProductCorrectly() {
        ProductRequest request = buildRequest();

        when(collectionRepository.findById(1L)).thenReturn(Optional.of(buildCollection()));
        when(designRepository.findById(1L)).thenReturn(Optional.of(buildDesign()));
        when(productRepository.save(any(Product.class)))
                .thenAnswer(invocation -> {
                    Product product = invocation.getArgument(0);
                    product.setId(1L);
                    return product;
                });

        ProductResponse response = productService.createProduct(request);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getNombre()).isEqualTo("Camiseta Oversize Cuervo Vinotinto");
        assertThat(response.getCategoria()).isEqualTo("Camiseta");
        assertThat(response.getPrecio()).isEqualByComparingTo(BigDecimal.valueOf(120000));
        assertThat(response.getEstado()).isEqualTo("ACTIVO");
        assertThat(response.getCollectionId()).isEqualTo(1L);
        assertThat(response.getCollectionNombre()).isEqualTo("Origen Cuervo 2026");
        assertThat(response.getDesignId()).isEqualTo(1L);
        assertThat(response.getDesignNombre()).isEqualTo("Cuervo Vinotinto Premium");
        assertThat(response.getLimiteUnidades()).isEqualTo(50);

        verify(collectionRepository).findById(1L);
        verify(designRepository).findById(1L);
        verify(productRepository).save(any(Product.class));
    }

    @Test
    @DisplayName("No debe crear producto si la colección no existe")
    void createProductShouldThrowExceptionWhenCollectionDoesNotExist() {
        ProductRequest request = buildRequest();

        when(collectionRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.createProduct(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Colección no encontrada");

        verify(collectionRepository).findById(1L);
    }

    @Test
    @DisplayName("No debe crear producto si el diseño no existe")
    void createProductShouldThrowExceptionWhenDesignDoesNotExist() {
        ProductRequest request = buildRequest();

        when(collectionRepository.findById(1L)).thenReturn(Optional.of(buildCollection()));
        when(designRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.createProduct(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Diseño no encontrado");

        verify(collectionRepository).findById(1L);
        verify(designRepository).findById(1L);
    }

    @Test
    @DisplayName("No debe crear producto si el diseño no pertenece a la colección")
    void createProductShouldThrowBusinessExceptionWhenDesignDoesNotBelongToCollection() {
        ProductRequest request = buildRequest();

        Collection collection = buildCollection();

        Collection anotherCollection = buildCollection();
        anotherCollection.setId(2L);
        anotherCollection.setNombre("Otra colección");
        anotherCollection.setLimiteUnidades(100);

        Design design = buildDesign();
        design.setCollection(anotherCollection);

        when(collectionRepository.findById(1L)).thenReturn(Optional.of(collection));
        when(designRepository.findById(1L)).thenReturn(Optional.of(design));

        assertThatThrownBy(() -> productService.createProduct(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("El diseño no pertenece a la colección seleccionada");

        verify(collectionRepository).findById(1L);
        verify(designRepository).findById(1L);
    }

    @Test
    @DisplayName("No debe crear producto si el límite de unidades es inválido")
    void createProductShouldThrowBusinessExceptionWhenProductLimitIsInvalid() {
        ProductRequest request = buildRequest();
        request.setLimiteUnidades(null);

        when(collectionRepository.findById(1L)).thenReturn(Optional.of(buildCollection()));
        when(designRepository.findById(1L)).thenReturn(Optional.of(buildDesign()));

        assertThatThrownBy(() -> productService.createProduct(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("El producto debe tener un límite de unidades válido");

        verify(collectionRepository).findById(1L);
        verify(designRepository).findById(1L);
    }

    @Test
    @DisplayName("No debe crear producto si el límite supera el límite de la colección")
    void createProductShouldThrowBusinessExceptionWhenProductLimitExceedsCollectionLimit() {
        ProductRequest request = buildRequest();
        request.setLimiteUnidades(150);

        when(collectionRepository.findById(1L)).thenReturn(Optional.of(buildCollection()));
        when(designRepository.findById(1L)).thenReturn(Optional.of(buildDesign()));

        assertThatThrownBy(() -> productService.createProduct(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("El límite del producto no puede superar el límite de la colección");

        verify(collectionRepository).findById(1L);
        verify(designRepository).findById(1L);
    }

    @Test
    @DisplayName("Debe listar todos los productos")
    void getAllProductsShouldReturnProducts() {
        when(productRepository.findAll()).thenReturn(List.of(buildProduct()));

        List<ProductResponse> response = productService.getAllProducts();

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getNombre()).isEqualTo("Camiseta Oversize Cuervo Vinotinto");
        assertThat(response.get(0).getLimiteUnidades()).isEqualTo(50);

        verify(productRepository).findAll();
    }

    @Test
    @DisplayName("Debe buscar producto por ID")
    void getProductByIdShouldReturnProduct() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(buildProduct()));

        ProductResponse response = productService.getProductById(1L);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getEstado()).isEqualTo("ACTIVO");
        assertThat(response.getLimiteUnidades()).isEqualTo(50);

        verify(productRepository).findById(1L);
    }

    @Test
    @DisplayName("Debe lanzar excepción cuando el producto no existe")
    void getProductByIdShouldThrowExceptionWhenProductDoesNotExist() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getProductById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Producto no encontrado");

        verify(productRepository).findById(99L);
    }

    @Test
    @DisplayName("Debe listar productos por colección")
    void getProductsByCollectionShouldReturnProducts() {
        when(productRepository.findByCollection_Id(1L)).thenReturn(List.of(buildProduct()));

        List<ProductResponse> response = productService.getProductsByCollection(1L);

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getCollectionId()).isEqualTo(1L);
        assertThat(response.get(0).getLimiteUnidades()).isEqualTo(50);

        verify(productRepository).findByCollection_Id(1L);
    }

    @Test
    @DisplayName("Debe listar productos por diseño")
    void getProductsByDesignShouldReturnProducts() {
        when(productRepository.findByDesign_Id(1L)).thenReturn(List.of(buildProduct()));

        List<ProductResponse> response = productService.getProductsByDesign(1L);

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getDesignId()).isEqualTo(1L);
        assertThat(response.get(0).getLimiteUnidades()).isEqualTo(50);

        verify(productRepository).findByDesign_Id(1L);
    }

    @Test
    @DisplayName("Debe listar productos activos")
    void getActiveProductsShouldReturnProducts() {
        when(productRepository.findByEstado("ACTIVO")).thenReturn(List.of(buildProduct()));

        List<ProductResponse> response = productService.getActiveProducts();

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getEstado()).isEqualTo("ACTIVO");
        assertThat(response.get(0).getLimiteUnidades()).isEqualTo(50);

        verify(productRepository).findByEstado("ACTIVO");
    }

    @Test
    @DisplayName("Debe guardar los datos de la tienda (slug, descuento, sello y fotos)")
    void createProductShouldSaveStoreData() {
        ProductRequest request = buildRequest();
        request.setSlug("camiseta-cuervo");
        request.setPrecioAnterior(BigDecimal.valueOf(150000));
        request.setSello("-20%");
        request.setSelloTipo("rojo");
        request.setMedia("{\"frente\":\"img/n/cuervo-frente.webp\"}");
        request.setDestacado(true);
        request.setOrden(3);

        when(collectionRepository.findById(1L)).thenReturn(Optional.of(buildCollection()));
        when(designRepository.findById(1L)).thenReturn(Optional.of(buildDesign()));
        when(productRepository.existsBySlug("camiseta-cuervo")).thenReturn(false);
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProductResponse response = productService.createProduct(request);

        assertThat(response.getSlug()).isEqualTo("camiseta-cuervo");
        assertThat(response.getPrecioAnterior()).isEqualByComparingTo(BigDecimal.valueOf(150000));
        assertThat(response.getSello()).isEqualTo("-20%");
        assertThat(response.getSelloTipo()).isEqualTo("rojo");
        assertThat(response.getMedia()).contains("cuervo-frente");
        assertThat(response.getDestacado()).isTrue();
        assertThat(response.getOrden()).isEqualTo(3);
    }

    @Test
    @DisplayName("No debe crear dos productos con el mismo slug")
    void createProductShouldRejectDuplicatedSlug() {
        ProductRequest request = buildRequest();
        request.setSlug("camiseta-cuervo");

        when(collectionRepository.findById(1L)).thenReturn(Optional.of(buildCollection()));
        when(designRepository.findById(1L)).thenReturn(Optional.of(buildDesign()));
        when(productRepository.existsBySlug("camiseta-cuervo")).thenReturn(true);

        assertThatThrownBy(() -> productService.createProduct(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("slug");
    }

    @Test
    @DisplayName("El precio anterior debe ser mayor que el precio actual")
    void createProductShouldRejectFakeDiscount() {
        ProductRequest request = buildRequest();
        request.setPrecioAnterior(BigDecimal.valueOf(100000));

        when(collectionRepository.findById(1L)).thenReturn(Optional.of(buildCollection()));
        when(designRepository.findById(1L)).thenReturn(Optional.of(buildDesign()));

        assertThatThrownBy(() -> productService.createProduct(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("precio anterior");
    }

    @Test
    @DisplayName("Debe buscar un producto por su slug")
    void getProductBySlugShouldReturnProduct() {
        Product product = buildProduct();
        product.setSlug("camiseta-cuervo");
        when(productRepository.findBySlug("camiseta-cuervo")).thenReturn(Optional.of(product));

        ProductResponse response = productService.getProductBySlug("camiseta-cuervo");

        assertThat(response.getSlug()).isEqualTo("camiseta-cuervo");
        assertThat(response.getDestacado()).isFalse();
    }

    @Test
    @DisplayName("Un slug que no existe responde producto no encontrado")
    void getProductBySlugShouldFailWhenMissing() {
        when(productRepository.findBySlug("no-existe")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getProductBySlug("no-existe"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("El administrador puede poner y quitar un descuento")
    void updateStoreDataShouldChangeDiscount() {
        Product product = buildProduct();
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProductResponse conDescuento = productService.updateStoreData(1L, new ProductStoreUpdateRequest(
                BigDecimal.valueOf(99000), BigDecimal.valueOf(120000), null, "-18%", "rojo", null, true, 1, null));

        assertThat(conDescuento.getPrecio()).isEqualByComparingTo(BigDecimal.valueOf(99000));
        assertThat(conDescuento.getPrecioAnterior()).isEqualByComparingTo(BigDecimal.valueOf(120000));
        assertThat(conDescuento.getDestacado()).isTrue();

        ProductResponse sinDescuento = productService.updateStoreData(1L, new ProductStoreUpdateRequest(
                null, null, true, "", null, null, null, null, "INACTIVO"));

        assertThat(sinDescuento.getPrecioAnterior()).isNull();
        assertThat(sinDescuento.getSello()).isNull();
        assertThat(sinDescuento.getEstado()).isEqualTo("INACTIVO");
    }

    @Test
    @DisplayName("No debe dejar un precio anterior menor que el nuevo precio")
    void updateStoreDataShouldRejectFakeDiscount() {
        Product product = buildProduct();
        product.setPrecioAnterior(BigDecimal.valueOf(150000));
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        assertThatThrownBy(() -> productService.updateStoreData(1L, new ProductStoreUpdateRequest(
                BigDecimal.valueOf(200000), null, null, null, null, null, null, null, null)))
                .isInstanceOf(BusinessException.class);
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

    private Collection buildCollection() {
        Collection collection = new Collection();
        collection.setId(1L);
        collection.setNombre("Origen Cuervo 2026");
        collection.setDescripcion("Primera colección urbana premium");
        collection.setFechaLanzamiento(LocalDateTime.now());
        collection.setLimiteUnidades(100);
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

    private Product buildProduct() {
        Product product = new Product();
        product.setId(1L);
        product.setNombre("Camiseta Oversize Cuervo Vinotinto");
        product.setDescripcion("Camiseta premium oversize de Origin Crow");
        product.setCategoria("Camiseta");
        product.setPrecio(BigDecimal.valueOf(120000));
        product.setLimiteUnidades(50);
        product.setEstado("ACTIVO");
        product.setFechaCreacion(LocalDateTime.now());
        product.setCollection(buildCollection());
        product.setDesign(buildDesign());
        return product;
    }
}