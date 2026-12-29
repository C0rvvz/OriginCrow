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
import com.origincrow.catalogservice.service.interfaces.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final CollectionRepository collectionRepository;
    private final DesignRepository designRepository;

    @Override
    public ProductResponse createProduct(ProductRequest request) {

        Collection collection = collectionRepository.findById(request.getCollectionId())
                .orElseThrow(() -> new ResourceNotFoundException("Colección no encontrada"));

        Design design = designRepository.findById(request.getDesignId())
                .orElseThrow(() -> new ResourceNotFoundException("Diseño no encontrado"));

        if (!design.getCollection().getId().equals(collection.getId())) {
            throw new BusinessException("El diseño no pertenece a la colección seleccionada");
        }

        if (request.getLimiteUnidades() == null || request.getLimiteUnidades() <= 0) {
            throw new BusinessException("El producto debe tener un límite de unidades válido");
        }

        if (collection.getLimiteUnidades() != null
                && request.getLimiteUnidades() > collection.getLimiteUnidades()) {
            throw new BusinessException("El límite del producto no puede superar el límite de la colección");
        }

        Product product = new Product();
        product.setNombre(request.getNombre());
        product.setDescripcion(request.getDescripcion());
        product.setCategoria(request.getCategoria());
        product.setPrecio(request.getPrecio());
        product.setEstado("ACTIVO");
        product.setFechaCreacion(LocalDateTime.now());
        product.setCollection(collection);
        product.setDesign(design);
        product.setLimiteUnidades(request.getLimiteUnidades());

        if (request.getSlug() != null && !request.getSlug().isBlank()) {
            if (productRepository.existsBySlug(request.getSlug())) {
                throw new BusinessException("Ya existe un producto con el slug " + request.getSlug());
            }
            product.setSlug(request.getSlug());
        }

        validarPrecioAnterior(request.getPrecio(), request.getPrecioAnterior());
        product.setPrecioAnterior(request.getPrecioAnterior());
        product.setSello(vacioANull(request.getSello()));
        product.setSelloTipo(vacioANull(request.getSelloTipo()));
        product.setMedia(vacioANull(request.getMedia()));
        product.setDestacado(Boolean.TRUE.equals(request.getDestacado()));
        product.setOrden(request.getOrden());

        Product savedProduct = productRepository.save(product);

        return mapToResponse(savedProduct);
    }

    @Override
    public List<ProductResponse> getAllProducts() {

        return productRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public ProductResponse getProductById(Long id) {

        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado"));

        return mapToResponse(product);
    }

    @Override
    public List<ProductResponse> getProductsByCollection(Long collectionId) {

        return productRepository.findByCollection_Id(collectionId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public List<ProductResponse> getProductsByDesign(Long designId) {

        return productRepository.findByDesign_Id(designId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public List<ProductResponse> getActiveProducts() {

        return productRepository.findByEstado("ACTIVO")
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public ProductResponse getProductBySlug(String slug) {

        Product product = productRepository.findBySlug(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado"));

        return mapToResponse(product);
    }

    @Override
    public ProductResponse updateStoreData(Long id, ProductStoreUpdateRequest request) {

        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado"));

        if (request.precio() != null) {
            product.setPrecio(request.precio());
        }

        if (Boolean.TRUE.equals(request.quitarDescuento())) {
            product.setPrecioAnterior(null);
        } else if (request.precioAnterior() != null) {
            product.setPrecioAnterior(request.precioAnterior());
        }

        validarPrecioAnterior(product.getPrecio(), product.getPrecioAnterior());

        if (request.sello() != null) {
            product.setSello(vacioANull(request.sello()));
        }
        if (request.selloTipo() != null) {
            product.setSelloTipo(vacioANull(request.selloTipo()));
        }
        if (request.media() != null) {
            product.setMedia(vacioANull(request.media()));
        }
        if (request.destacado() != null) {
            product.setDestacado(request.destacado());
        }
        if (request.orden() != null) {
            product.setOrden(request.orden());
        }
        if (request.estado() != null) {
            product.setEstado(request.estado());
        }

        return mapToResponse(productRepository.save(product));
    }

    /** Un precio anterior solo tiene sentido si es mayor que el precio actual (descuento real). */
    private static void validarPrecioAnterior(BigDecimal precio, BigDecimal precioAnterior) {
        if (precioAnterior != null && precio != null && precioAnterior.compareTo(precio) <= 0) {
            throw new BusinessException("El precio anterior debe ser mayor que el precio actual");
        }
    }

    private static String vacioANull(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    private ProductResponse mapToResponse(Product product) {

        ProductResponse response = new ProductResponse(
                product.getId(),
                product.getNombre(),
                product.getDescripcion(),
                product.getCategoria(),
                product.getPrecio(),
                product.getEstado(),
                product.getFechaCreacion(),
                product.getCollection().getId(),
                product.getCollection().getNombre(),
                product.getDesign().getId(),
                product.getDesign().getNombre(),
                product.getLimiteUnidades()
        );

        response.setSlug(product.getSlug());
        response.setPrecioAnterior(product.getPrecioAnterior());
        response.setSello(product.getSello());
        response.setSelloTipo(product.getSelloTipo());
        response.setMedia(product.getMedia());
        response.setDestacado(Boolean.TRUE.equals(product.getDestacado()));
        response.setOrden(product.getOrden());

        return response;
    }
}