package com.origincrow.catalogservice.controller;

import com.origincrow.catalogservice.dto.CollectionRequest;
import com.origincrow.catalogservice.dto.CollectionResponse;
import com.origincrow.catalogservice.service.interfaces.CollectionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/collections")
@RequiredArgsConstructor
public class CollectionController {

    private final CollectionService collectionService;

    @PostMapping
    public ResponseEntity<CollectionResponse> createCollection(@Valid @RequestBody CollectionRequest request) {
        CollectionResponse response = collectionService.createCollection(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<List<CollectionResponse>> getAllCollections() {
        List<CollectionResponse> response = collectionService.getAllCollections();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<CollectionResponse> getCollectionById(@PathVariable Long id) {
        CollectionResponse response = collectionService.getCollectionById(id);
        return ResponseEntity.ok(response);
    }
}