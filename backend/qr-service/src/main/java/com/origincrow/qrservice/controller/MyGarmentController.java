package com.origincrow.qrservice.controller;

import com.origincrow.qrservice.dto.ClaimGarmentRequest;
import com.origincrow.qrservice.dto.MyGarmentResponse;
import com.origincrow.qrservice.dto.MyScanResponse;
import com.origincrow.qrservice.dto.MyVerificationResponse;
import com.origincrow.qrservice.dto.OwnerStatusResponse;
import com.origincrow.qrservice.exception.ErrorResponse;
import com.origincrow.qrservice.service.garments.MyGarmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

/**
 * Prendas del cliente. El API Gateway valida el token y envía X-User-Id
 * (borra el que mande el navegador), así que aquí ese id es confiable.
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class MyGarmentController {

    private static final String HEADER_USER_ID = "X-User-Id";

    private final MyGarmentService myGarmentService;

    @PostMapping("/my-garments")
    public ResponseEntity<?> claim(
            @RequestHeader(value = HEADER_USER_ID, required = false) Long customerId,
            @Valid @RequestBody ClaimGarmentRequest request
    ) {
        if (customerId == null) {
            return unauthorized();
        }
        MyGarmentResponse response = myGarmentService.claim(customerId, request.token());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/my-garments")
    public ResponseEntity<?> getMyGarments(@RequestHeader(value = HEADER_USER_ID, required = false) Long customerId) {
        if (customerId == null) {
            return unauthorized();
        }
        return ResponseEntity.ok(myGarmentService.getMyGarments(customerId));
    }

    @GetMapping("/my-garments/scans")
    public ResponseEntity<?> getMyScans(@RequestHeader(value = HEADER_USER_ID, required = false) Long customerId) {
        if (customerId == null) {
            return unauthorized();
        }
        java.util.List<MyScanResponse> response = myGarmentService.getMyScans(customerId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/my-garments/verify/{token}")
    public ResponseEntity<?> verify(
            @RequestHeader(value = HEADER_USER_ID, required = false) Long customerId,
            @PathVariable String token
    ) {
        if (customerId == null) {
            return unauthorized();
        }
        MyVerificationResponse response = myGarmentService.verify(customerId, token);
        return ResponseEntity.ok(response);
    }

    /** Público: si la prenda ya tiene dueño registrado (sin decir quién). No suma escaneos. */
    @GetMapping("/public/qr/{token}/owner")
    public ResponseEntity<OwnerStatusResponse> ownerStatus(@PathVariable String token) {
        return ResponseEntity.ok(myGarmentService.ownerStatus(token));
    }

    private static ResponseEntity<ErrorResponse> unauthorized() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(new ErrorResponse("Inicia sesión para ver tus prendas", 401, LocalDateTime.now()));
    }
}
