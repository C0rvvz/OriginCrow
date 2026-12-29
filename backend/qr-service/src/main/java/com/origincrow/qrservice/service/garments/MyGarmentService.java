package com.origincrow.qrservice.service.garments;

import com.origincrow.qrservice.client.CatalogClient;
import com.origincrow.qrservice.client.DesignClientResponse;
import com.origincrow.qrservice.client.GarmentClient;
import com.origincrow.qrservice.client.GarmentUnitClientResponse;
import com.origincrow.qrservice.client.ProductClientResponse;
import com.origincrow.qrservice.dto.MyGarmentResponse;
import com.origincrow.qrservice.dto.MyScanResponse;
import com.origincrow.qrservice.dto.MyVerificationResponse;
import com.origincrow.qrservice.dto.OwnerStatusResponse;
import com.origincrow.qrservice.dto.QrAuthenticityResponse;
import com.origincrow.qrservice.entity.GarmentClaim;
import com.origincrow.qrservice.entity.QrScanLog;
import com.origincrow.qrservice.entity.QrToken;
import com.origincrow.qrservice.exception.BusinessException;
import com.origincrow.qrservice.exception.ResourceNotFoundException;
import com.origincrow.qrservice.repository.GarmentClaimRepository;
import com.origincrow.qrservice.repository.QrScanLogRepository;
import com.origincrow.qrservice.repository.QrTokenRepository;
import com.origincrow.qrservice.service.interfaces.QrTokenService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * "Mis prendas": el cliente vincula a su perfil una prenda que compró escaneando su QR,
 * y consulta las prendas que ha verificado con la sesión iniciada.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MyGarmentService {

    private static final String ESTADO_ACTIVO = "ACTIVO";

    /** Solo se puede vincular una prenda que ya salió de la tienda. */
    private static final Set<String> VENDIDAS = Set.of("VENDIDA", "ENTREGADA");

    private final QrTokenRepository qrTokenRepository;
    private final GarmentClaimRepository claimRepository;
    private final QrScanLogRepository scanLogRepository;
    private final GarmentClient garmentClient;
    private final CatalogClient catalogClient;
    private final QrTokenService qrTokenService;

    public MyGarmentResponse claim(Long customerId, String token) {
        QrToken qrToken = qrTokenRepository.findByToken(token.trim())
                .orElseThrow(() -> new ResourceNotFoundException("No encontramos una prenda con ese código"));

        if (!ESTADO_ACTIVO.equals(qrToken.getEstado())) {
            throw new BusinessException("El QR de esta prenda no está activo");
        }

        GarmentClaim existing = claimRepository.findByGarmentUnitId(qrToken.getGarmentUnitId()).orElse(null);

        if (existing != null) {
            if (existing.getCustomerId().equals(customerId)) {
                return toResponse(existing, qrToken.getToken(), new HashMap<>());
            }
            throw new BusinessException("Esta prenda ya está vinculada a otra cuenta");
        }

        GarmentUnitClientResponse garment = garmentClient.getGarmentUnitById(qrToken.getGarmentUnitId());

        if (!VENDIDAS.contains(garment.estadoComercial())) {
            throw new BusinessException("Esta prenda todavía no se ha vendido; podrás vincularla cuando sea tuya");
        }

        GarmentClaim claim = new GarmentClaim();
        claim.setGarmentUnitId(qrToken.getGarmentUnitId());
        claim.setQrTokenId(qrToken.getId());
        claim.setCustomerId(customerId);
        claim.setFechaVinculacion(LocalDateTime.now(ZoneId.systemDefault()));

        try {
            claim = claimRepository.saveAndFlush(claim);
        } catch (DataIntegrityViolationException exception) {
            // Otro cliente la vinculó al mismo tiempo: la restricción única lo impidió.
            throw new BusinessException("Esta prenda ya está vinculada a otra cuenta", exception);
        }

        Map<Long, ProductClientResponse> products = new HashMap<>();
        return toResponse(claim, qrToken.getToken(), garment, products);
    }

    public List<MyGarmentResponse> getMyGarments(Long customerId) {
        List<GarmentClaim> claims = claimRepository.findByCustomerIdOrderByFechaVinculacionDescIdDesc(customerId);

        Map<Long, String> tokens = qrTokenRepository.findAllById(
                        claims.stream().map(GarmentClaim::getQrTokenId).toList())
                .stream()
                .collect(Collectors.toMap(QrToken::getId, QrToken::getToken));

        Map<Long, ProductClientResponse> products = new HashMap<>();

        return claims.stream()
                .map(claim -> toResponse(claim, tokens.get(claim.getQrTokenId()), products))
                .toList();
    }

    public List<MyScanResponse> getMyScans(Long customerId) {
        List<QrScanLog> scans = scanLogRepository.findTop100ByCustomerIdOrderByFechaDescIdDesc(customerId);

        Set<Long> mine = claimRepository.findByCustomerIdOrderByFechaVinculacionDescIdDesc(customerId).stream()
                .map(GarmentClaim::getGarmentUnitId)
                .collect(Collectors.toSet());

        Map<Long, GarmentUnitClientResponse> garments = new HashMap<>();
        Map<Long, ProductClientResponse> products = new HashMap<>();

        return scans.stream().map(scan -> {
            ProductClientResponse product = null;
            if (scan.getGarmentUnitId() != null) {
                GarmentUnitClientResponse garment = garments.computeIfAbsent(scan.getGarmentUnitId(), this::safeGarment);
                if (garment != null) {
                    product = products.computeIfAbsent(garment.productId(), this::safeProduct);
                }
            }
            return new MyScanResponse(
                    scan.getId(),
                    scan.getTokenConsultado(),
                    scan.getResultado(),
                    scan.getFecha(),
                    scan.getGarmentUnitId(),
                    product == null ? null : product.nombre(),
                    product == null ? null : product.slug(),
                    scan.getGarmentUnitId() != null && mine.contains(scan.getGarmentUnitId())
            );
        }).toList();
    }

    /** Verificación con sesión: deja el escaneo a nombre del cliente y dice si la prenda es suya. */
    public MyVerificationResponse verify(Long customerId, String token) {
        QrAuthenticityResponse prenda = qrTokenService.getAuthenticity(token, customerId);
        GarmentClaim claim = claimRepository.findByGarmentUnitId(prenda.garmentUnitId()).orElse(null);

        boolean registrada = claim != null;
        boolean esMia = registrada && claim.getCustomerId().equals(customerId);
        boolean sePuedeVincular = !registrada && VENDIDAS.contains(prenda.estadoComercial());

        return new MyVerificationResponse(prenda, registrada, esMia, sePuedeVincular);
    }

    /** Público: solo dice si la prenda ya tiene dueño registrado, sin decir quién. */
    public OwnerStatusResponse ownerStatus(String token) {
        QrToken qrToken = qrTokenRepository.findByToken(token)
                .orElseThrow(() -> new ResourceNotFoundException("QR no encontrado"));
        return new OwnerStatusResponse(claimRepository.existsByGarmentUnitId(qrToken.getGarmentUnitId()));
    }

    private MyGarmentResponse toResponse(GarmentClaim claim, String token, Map<Long, ProductClientResponse> products) {
        return toResponse(claim, token, safeGarment(claim.getGarmentUnitId()), products);
    }

    private MyGarmentResponse toResponse(
            GarmentClaim claim,
            String token,
            GarmentUnitClientResponse garment,
            Map<Long, ProductClientResponse> products
    ) {
        ProductClientResponse product = garment == null ? null
                : products.computeIfAbsent(garment.productId(), this::safeProduct);
        DesignClientResponse design = garment == null ? null : safeDesign(garment.designId());

        return new MyGarmentResponse(
                claim.getId(),
                claim.getGarmentUnitId(),
                token,
                claim.getFechaVinculacion(),
                garment == null ? null : garment.numeroEdicion(),
                product == null ? null : product.limiteUnidades(),
                garment == null ? null : garment.talla(),
                garment == null ? null : garment.color(),
                garment == null ? null : garment.productId(),
                product == null ? null : product.nombre(),
                product == null ? null : product.slug(),
                product == null ? null : product.media(),
                product == null ? null : product.collectionNombre(),
                design == null ? null : design.nombre()
        );
    }

    // Si otro servicio no responde, "mis prendas" se muestra igual con los datos que haya.

    private GarmentUnitClientResponse safeGarment(Long id) {
        try {
            return garmentClient.getGarmentUnitById(id);
        } catch (RuntimeException exception) {
            log.warn("No se pudo consultar la prenda {}: {}", id, exception.getMessage());
            return null;
        }
    }

    private ProductClientResponse safeProduct(Long id) {
        if (id == null) {
            return null;
        }
        try {
            return catalogClient.getProduct(id);
        } catch (RuntimeException exception) {
            log.warn("No se pudo consultar el producto {}: {}", id, exception.getMessage());
            return null;
        }
    }

    private DesignClientResponse safeDesign(Long id) {
        if (id == null) {
            return null;
        }
        try {
            return catalogClient.getDesign(id);
        } catch (RuntimeException exception) {
            log.warn("No se pudo consultar el diseño {}: {}", id, exception.getMessage());
            return null;
        }
    }
}
