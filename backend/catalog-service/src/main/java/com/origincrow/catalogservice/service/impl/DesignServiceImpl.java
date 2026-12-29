package com.origincrow.catalogservice.service.impl;

import com.origincrow.catalogservice.dto.DesignRequest;
import com.origincrow.catalogservice.dto.DesignResponse;
import com.origincrow.catalogservice.entity.Collection;
import com.origincrow.catalogservice.entity.Design;
import com.origincrow.catalogservice.exception.BusinessException;
import com.origincrow.catalogservice.exception.ResourceNotFoundException;
import com.origincrow.catalogservice.repository.CollectionRepository;
import com.origincrow.catalogservice.repository.DesignRepository;
import com.origincrow.catalogservice.repository.ProductRepository;
import com.origincrow.catalogservice.service.interfaces.DesignService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class DesignServiceImpl implements DesignService {

    static final String BORRADOR = "BORRADOR";
    static final String EN_REVISION = "EN_REVISION";
    static final String APROBADO = "APROBADO";
    static final String ACTIVO = "ACTIVO";
    static final String ARCHIVADO = "ARCHIVADO";

    /** Pasos permitidos. ACTIVO es el estado de los diseños creados antes del estudio (equivale a aprobado). */
    private static final Map<String, Set<String>> TRANSICIONES = Map.of(
            BORRADOR, Set.of(EN_REVISION, ARCHIVADO),
            EN_REVISION, Set.of(BORRADOR, APROBADO, ARCHIVADO),
            APROBADO, Set.of(BORRADOR, ARCHIVADO),
            ACTIVO, Set.of(BORRADOR, APROBADO, ARCHIVADO),
            ARCHIVADO, Set.of(BORRADOR)
    );

    private final DesignRepository designRepository;
    private final CollectionRepository collectionRepository;
    private final ProductRepository productRepository;

    @Override
    public DesignResponse createDesign(DesignRequest request) {

        Collection collection = collectionRepository.findById(request.getCollectionId())
                .orElseThrow(() -> new ResourceNotFoundException("Colección no encontrada"));

        LocalDateTime now = LocalDateTime.now();
        Design design = new Design();
        design.setNombre(request.getNombre().trim());
        design.setDescripcion(request.getDescripcion());
        design.setImagenUrl(request.getImagenUrl());
        design.setColorPrincipal(request.getColorPrincipal());
        design.setEstado(request.getEstado() == null || request.getEstado().isBlank() ? ACTIVO : request.getEstado());
        design.setFechaCreacion(now);
        design.setFechaActualizacion(now);
        design.setCollection(collection);
        design.setPrenda(blankToNull(request.getPrenda()));
        design.setDatos(blankToNull(request.getDatos()));

        return mapToResponse(designRepository.save(design));
    }

    @Override
    public List<DesignResponse> getAllDesigns() {

        return designRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public DesignResponse getDesignById(Long id) {
        return mapToResponse(load(id));
    }

    @Override
    public List<DesignResponse> getDesignsByCollection(Long collectionId) {

        return designRepository.findByCollection_Id(collectionId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public DesignResponse updateDesign(Long id, DesignRequest request) {
        Design design = load(id);

        if ((APROBADO.equals(design.getEstado()) || ACTIVO.equals(design.getEstado()))
                && !productRepository.findByDesign_Id(id).isEmpty()) {
            throw new BusinessException("Este diseño ya está en productos de la tienda: duplícalo para hacer cambios");
        }

        if (!design.getCollection().getId().equals(request.getCollectionId())) {
            Collection collection = collectionRepository.findById(request.getCollectionId())
                    .orElseThrow(() -> new ResourceNotFoundException("Colección no encontrada"));
            design.setCollection(collection);
        }

        design.setNombre(request.getNombre().trim());
        design.setDescripcion(request.getDescripcion());
        design.setImagenUrl(request.getImagenUrl());
        design.setColorPrincipal(request.getColorPrincipal());
        design.setPrenda(blankToNull(request.getPrenda()));
        design.setDatos(blankToNull(request.getDatos()));
        design.setFechaActualizacion(LocalDateTime.now());

        // un diseño aprobado que se edita vuelve a borrador para revisarlo otra vez
        if (APROBADO.equals(design.getEstado())) {
            design.setEstado(BORRADOR);
        }

        return mapToResponse(designRepository.save(design));
    }

    @Override
    public DesignResponse changeState(Long id, String estado, String rolUsuario) {
        Design design = load(id);
        String actual = design.getEstado() == null ? ACTIVO : design.getEstado();

        if (actual.equals(estado)) {
            return mapToResponse(design);
        }

        if (!TRANSICIONES.getOrDefault(actual, Set.of()).contains(estado)) {
            throw new BusinessException("No se puede pasar un diseño de " + actual + " a " + estado);
        }

        if (APROBADO.equals(estado) && !"ADMINISTRADOR".equals(rolUsuario)) {
            throw new BusinessException("Solo el administrador puede aprobar un diseño");
        }

        if (ARCHIVADO.equals(estado) && productRepository.findByDesign_Id(id).stream()
                .anyMatch(p -> "ACTIVO".equals(p.getEstado()))) {
            throw new BusinessException("Hay productos activos con este diseño: desactívalos antes de archivarlo");
        }

        design.setEstado(estado);
        design.setFechaActualizacion(LocalDateTime.now());
        return mapToResponse(designRepository.save(design));
    }

    @Override
    public void deleteDesign(Long id) {
        Design design = load(id);
        if (!productRepository.findByDesign_Id(id).isEmpty()) {
            throw new BusinessException("Este diseño tiene productos en la tienda: archívalo en vez de borrarlo");
        }
        designRepository.delete(design);
    }

    private Design load(Long id) {
        return designRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Diseño no encontrado"));
    }

    private static String blankToNull(String valor) {
        return valor == null || valor.isBlank() ? null : valor;
    }

    private DesignResponse mapToResponse(Design design) {

        DesignResponse response = new DesignResponse(
                design.getId(),
                design.getNombre(),
                design.getDescripcion(),
                design.getImagenUrl(),
                design.getColorPrincipal(),
                design.getEstado(),
                design.getFechaCreacion(),
                design.getCollection().getId(),
                design.getCollection().getNombre()
        );
        response.setPrenda(design.getPrenda());
        response.setDatos(design.getDatos());
        response.setFechaActualizacion(design.getFechaActualizacion() == null
                ? design.getFechaCreacion() : design.getFechaActualizacion());
        response.setProductos(design.getId() == null ? 0 : productRepository.countByDesign_Id(design.getId()));
        return response;
    }
}
