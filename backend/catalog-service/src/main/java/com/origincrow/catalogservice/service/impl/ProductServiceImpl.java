package com.origincrow.catalogservice.service.impl;

import com.origincrow.catalogservice.dto.ProductRequest;
import com.origincrow.catalogservice.dto.ProductResponse;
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

    private ProductResponse mapToResponse(Product product) {

        return new ProductResponse(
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
    }
}