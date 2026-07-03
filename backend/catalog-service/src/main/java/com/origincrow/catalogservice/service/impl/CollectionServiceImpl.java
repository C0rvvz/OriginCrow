package com.origincrow.catalogservice.service.impl;

import com.origincrow.catalogservice.dto.CollectionRequest;
import com.origincrow.catalogservice.dto.CollectionResponse;
import com.origincrow.catalogservice.entity.Collection;
import com.origincrow.catalogservice.repository.CollectionRepository;
import com.origincrow.catalogservice.service.interfaces.CollectionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import com.origincrow.catalogservice.exception.ResourceNotFoundException;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CollectionServiceImpl implements CollectionService {

    private final CollectionRepository collectionRepository;

    @Override
    public CollectionResponse createCollection(CollectionRequest request) {

        Collection collection = new Collection();
        collection.setNombre(request.getNombre());
        collection.setDescripcion(request.getDescripcion());
        collection.setFechaLanzamiento(request.getFechaLanzamiento());
        collection.setLimiteUnidades(request.getLimiteUnidades());
        collection.setFechaCreacion(LocalDateTime.now());
        collection.setEstado("ACTIVA");

        Collection savedCollection = collectionRepository.save(collection);

        return mapToResponse(savedCollection);
    }

    @Override
    public List<CollectionResponse> getAllCollections() {

        return collectionRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public CollectionResponse getCollectionById(Long id) {

        Collection collection = collectionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Colección no encontrada"));

        return mapToResponse(collection);
    }

    private CollectionResponse mapToResponse(Collection collection) {

        return new CollectionResponse(
                collection.getId(),
                collection.getNombre(),
                collection.getDescripcion(),
                collection.getFechaLanzamiento(),
                collection.getEstado(),
                collection.getFechaCreacion(),
                collection.getLimiteUnidades()
        );
    }
}