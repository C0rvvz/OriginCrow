package com.origincrow.productionservice.controller;

import com.origincrow.productionservice.dto.QualityReviewRequest;
import com.origincrow.productionservice.dto.QualityReviewResponse;
import com.origincrow.productionservice.service.interfaces.QualityReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/quality-reviews")
@RequiredArgsConstructor
public class QualityReviewController {

    private final QualityReviewService qualityReviewService;

    /** X-User-Id lo agrega el API Gateway con el usuario autenticado; no lo envía el cliente. */
    @PostMapping
    public ResponseEntity<QualityReviewResponse> createReview(
            @Valid @RequestBody QualityReviewRequest request,
            @RequestHeader(value = "X-User-Id", required = false) Long revisorId
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(qualityReviewService.createReview(request, revisorId));
    }

    @GetMapping
    public ResponseEntity<List<QualityReviewResponse>> getAllReviews() {
        return ResponseEntity.ok(qualityReviewService.getAllReviews());
    }

    @GetMapping("/garment-unit/{garmentUnitId}")
    public ResponseEntity<List<QualityReviewResponse>> getReviewsByGarmentUnit(@PathVariable Long garmentUnitId) {
        return ResponseEntity.ok(qualityReviewService.getReviewsByGarmentUnit(garmentUnitId));
    }
}
