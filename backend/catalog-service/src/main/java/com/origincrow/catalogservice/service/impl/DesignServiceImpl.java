package com.origincrow.catalogservice.service.impl;

import com.origincrow.catalogservice.dto.DesignRequest;
import com.origincrow.catalogservice.dto.DesignResponse;
import com.origincrow.catalogservice.entity.Collection;
import com.origincrow.catalogservice.entity.Design;
import com.origincrow.catalogservice.repository.CollectionRepository;
import com.origincrow.catalogservice.repository.DesignRepository;
import com.origincrow.catalogservice.service.interfaces.DesignService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import com.origincrow.catalogservice.exception.ResourceNotFoundException;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DesignServiceImpl implements DesignService {

    private final DesignRepository designRepository;
    private final CollectionRepository collectionRepository;

    @Override
    public DesignResponse createDesign(DesignRequest request) {

        Collection collection = collectionRepository.findById(request.getCollectionId())
                .orElseThrow(() -> new ResourceNotFoundException("Colección no encontrada"));

        Design design = new Design();
        design.setNombre(request.getNombre());
        design.setDescripcion(request.getDescripcion());
        design.setImagenUrl(request.getImagenUrl());
        design.setColorPrincipal(request.getColorPrincipal());
        design.setEstado("ACTIVO");
        design.setFechaCreacion(LocalDateTime.now());
        design.setCollection(collection);

        Design savedDesign = designRepository.save(design);

        return mapToResponse(savedDesign);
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

        Design design = designRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Diseño no encontrado"));

        return mapToResponse(design);
    }

    @Override
    public List<DesignResponse> getDesignsByCollection(Long collectionId) {

        return designRepository.findByCollection_Id(collectionId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private DesignResponse mapToResponse(Design design) {

        return new DesignResponse(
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
    }
}