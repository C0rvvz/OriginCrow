package com.origincrow.catalogservice.service.interfaces;

import com.origincrow.catalogservice.dto.CollectionRequest;
import com.origincrow.catalogservice.dto.CollectionResponse;

import java.util.List;

public interface CollectionService {

    CollectionResponse createCollection(CollectionRequest request);

    List<CollectionResponse> getAllCollections();

    CollectionResponse getCollectionById(Long id);
}