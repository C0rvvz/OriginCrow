package com.origincrow.catalogservice.controller;

import com.origincrow.catalogservice.dto.DesignRequest;
import com.origincrow.catalogservice.dto.DesignResponse;
import com.origincrow.catalogservice.service.interfaces.DesignService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/designs")
@RequiredArgsConstructor
public class DesignController {

    private final DesignService designService;

    @PostMapping
    public ResponseEntity<DesignResponse> createDesign(@Valid @RequestBody DesignRequest request) {
        DesignResponse response = designService.createDesign(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<List<DesignResponse>> getAllDesigns() {
        List<DesignResponse> response = designService.getAllDesigns();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<DesignResponse> getDesignById(@PathVariable Long id) {
        DesignResponse response = designService.getDesignById(id);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/collection/{collectionId}")
    public ResponseEntity<List<DesignResponse>> getDesignsByCollection(@PathVariable Long collectionId) {
        List<DesignResponse> response = designService.getDesignsByCollection(collectionId);
        return ResponseEntity.ok(response);
    }
}