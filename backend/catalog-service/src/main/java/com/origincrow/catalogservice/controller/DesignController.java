package com.origincrow.catalogservice.controller;

import com.origincrow.catalogservice.dto.DesignRequest;
import com.origincrow.catalogservice.dto.DesignResponse;
import com.origincrow.catalogservice.dto.DesignStateRequest;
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

    /** Guardar desde el estudio. */
    @PutMapping("/{id}")
    public ResponseEntity<DesignResponse> updateDesign(@PathVariable Long id, @Valid @RequestBody DesignRequest request) {
        return ResponseEntity.ok(designService.updateDesign(id, request));
    }

    /** BORRADOR → EN_REVISION → APROBADO. Solo el administrador aprueba (el rol lo envía el API Gateway). */
    @PatchMapping("/{id}/estado")
    public ResponseEntity<DesignResponse> changeState(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Role", required = false) String rol,
            @Valid @RequestBody DesignStateRequest request
    ) {
        return ResponseEntity.ok(designService.changeState(id, request.estado(), rol));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDesign(@PathVariable Long id) {
        designService.deleteDesign(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/collection/{collectionId}")
    public ResponseEntity<List<DesignResponse>> getDesignsByCollection(@PathVariable Long collectionId) {
        List<DesignResponse> response = designService.getDesignsByCollection(collectionId);
        return ResponseEntity.ok(response);
    }
}