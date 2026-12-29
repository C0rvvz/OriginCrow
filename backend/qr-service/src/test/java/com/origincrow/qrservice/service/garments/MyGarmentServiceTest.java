package com.origincrow.qrservice.service.garments;

import com.origincrow.qrservice.client.CatalogClient;
import com.origincrow.qrservice.client.GarmentClient;
import com.origincrow.qrservice.client.GarmentUnitClientResponse;
import com.origincrow.qrservice.client.ProductClientResponse;
import com.origincrow.qrservice.dto.MyGarmentResponse;
import com.origincrow.qrservice.dto.MyScanResponse;
import com.origincrow.qrservice.entity.GarmentClaim;
import com.origincrow.qrservice.entity.QrScanLog;
import com.origincrow.qrservice.entity.QrToken;
import com.origincrow.qrservice.exception.BusinessException;
import com.origincrow.qrservice.exception.ResourceNotFoundException;
import com.origincrow.qrservice.repository.GarmentClaimRepository;
import com.origincrow.qrservice.repository.QrScanLogRepository;
import com.origincrow.qrservice.repository.QrTokenRepository;
import com.origincrow.qrservice.service.interfaces.QrTokenService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MyGarmentServiceTest {

    @Mock private QrTokenRepository qrTokenRepository;
    @Mock private GarmentClaimRepository claimRepository;
    @Mock private QrScanLogRepository scanLogRepository;
    @Mock private GarmentClient garmentClient;
    @Mock private CatalogClient catalogClient;
    @Mock private QrTokenService qrTokenService;

    @InjectMocks
    private MyGarmentService service;

    @Test
    @DisplayName("El cliente vincula una prenda vendida a su perfil")
    void claimShouldLinkSoldGarment() {
        when(qrTokenRepository.findByToken("tok-1")).thenReturn(Optional.of(qr("ACTIVO")));
        when(claimRepository.findByGarmentUnitId(7L)).thenReturn(Optional.empty());
        when(garmentClient.getGarmentUnitById(7L)).thenReturn(garment("VENDIDA"));
        when(catalogClient.getProduct(3L)).thenReturn(product());
        when(claimRepository.saveAndFlush(any(GarmentClaim.class))).thenAnswer(invocation -> {
            GarmentClaim claim = invocation.getArgument(0);
            claim.setId(99L);
            return claim;
        });

        MyGarmentResponse response = service.claim(42L, " tok-1 ");

        assertThat(response.id()).isEqualTo(99L);
        assertThat(response.productoNombre()).isEqualTo("Hoodie Rojo");
        assertThat(response.productoSlug()).isEqualTo("hoodie-rojo");
        assertThat(response.numeroEdicion()).isEqualTo(4);
        assertThat(response.limiteUnidades()).isEqualTo(30);
    }

    @Test
    @DisplayName("No deja vincular una prenda que sigue en la tienda")
    void claimShouldRejectUnsoldGarment() {
        when(qrTokenRepository.findByToken("tok-1")).thenReturn(Optional.of(qr("ACTIVO")));
        when(claimRepository.findByGarmentUnitId(7L)).thenReturn(Optional.empty());
        when(garmentClient.getGarmentUnitById(7L)).thenReturn(garment("DISPONIBLE"));

        assertThatThrownBy(() -> service.claim(42L, "tok-1"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("todavía no se ha vendido");
        verify(claimRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("No deja vincular una prenda que ya es de otra cuenta")
    void claimShouldRejectGarmentOwnedByOther() {
        when(qrTokenRepository.findByToken("tok-1")).thenReturn(Optional.of(qr("ACTIVO")));
        when(claimRepository.findByGarmentUnitId(7L)).thenReturn(Optional.of(claim(5L)));

        assertThatThrownBy(() -> service.claim(42L, "tok-1"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("otra cuenta");
    }

    @Test
    @DisplayName("Vincular dos veces la misma prenda propia no la duplica")
    void claimShouldBeIdempotentForOwner() {
        when(qrTokenRepository.findByToken("tok-1")).thenReturn(Optional.of(qr("ACTIVO")));
        when(claimRepository.findByGarmentUnitId(7L)).thenReturn(Optional.of(claim(42L)));
        when(garmentClient.getGarmentUnitById(7L)).thenReturn(garment("VENDIDA"));
        when(catalogClient.getProduct(3L)).thenReturn(product());

        MyGarmentResponse response = service.claim(42L, "tok-1");

        assertThat(response.garmentUnitId()).isEqualTo(7L);
        verify(claimRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("Si dos clientes la vinculan a la vez, el segundo recibe un error claro")
    void claimShouldHandleRace() {
        when(qrTokenRepository.findByToken("tok-1")).thenReturn(Optional.of(qr("ACTIVO")));
        when(claimRepository.findByGarmentUnitId(7L)).thenReturn(Optional.empty());
        when(garmentClient.getGarmentUnitById(7L)).thenReturn(garment("ENTREGADA"));
        when(claimRepository.saveAndFlush(any(GarmentClaim.class))).thenThrow(new DataIntegrityViolationException("uk"));

        assertThatThrownBy(() -> service.claim(42L, "tok-1"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("otra cuenta");
    }

    @Test
    @DisplayName("Un QR inexistente o inactivo no se puede vincular")
    void claimShouldRejectMissingOrInactiveQr() {
        when(qrTokenRepository.findByToken("nada")).thenReturn(Optional.empty());
        when(qrTokenRepository.findByToken("tok-1")).thenReturn(Optional.of(qr("INACTIVO")));

        assertThatThrownBy(() -> service.claim(42L, "nada")).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.claim(42L, "tok-1")).isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("Mis escaneos marcan cuáles prendas son mías y aguantan fallos de otros servicios")
    void getMyScansShouldMarkOwnedGarments() {
        QrScanLog mia = scan(1L, 7L);
        QrScanLog ajena = scan(2L, 8L);
        QrScanLog inventada = scan(3L, null);
        when(scanLogRepository.findTop100ByCustomerIdOrderByFechaDescIdDesc(42L)).thenReturn(List.of(mia, ajena, inventada));
        when(claimRepository.findByCustomerIdOrderByFechaVinculacionDescIdDesc(42L)).thenReturn(List.of(claim(42L)));
        when(garmentClient.getGarmentUnitById(7L)).thenReturn(garment("VENDIDA"));
        when(garmentClient.getGarmentUnitById(8L)).thenThrow(new ResourceNotFoundException("caído"));
        when(catalogClient.getProduct(3L)).thenReturn(product());

        List<MyScanResponse> scans = service.getMyScans(42L);

        assertThat(scans).extracting(MyScanResponse::esMia).containsExactly(true, false, false);
        assertThat(scans.get(0).productoNombre()).isEqualTo("Hoodie Rojo");
        assertThat(scans.get(1).productoNombre()).isNull();
    }

    @Test
    @DisplayName("La consulta pública de dueño solo dice si está registrada")
    void ownerStatusShouldOnlySayIfRegistered() {
        when(qrTokenRepository.findByToken("tok-1")).thenReturn(Optional.of(qr("ACTIVO")));
        when(claimRepository.existsByGarmentUnitId(7L)).thenReturn(true);

        assertThat(service.ownerStatus("tok-1").registrada()).isTrue();
    }

    private static QrToken qr(String estado) {
        QrToken qr = new QrToken();
        qr.setId(11L);
        qr.setGarmentUnitId(7L);
        qr.setToken("tok-1");
        qr.setEstado(estado);
        return qr;
    }

    private static GarmentClaim claim(Long customerId) {
        GarmentClaim claim = new GarmentClaim();
        claim.setId(1L);
        claim.setGarmentUnitId(7L);
        claim.setQrTokenId(11L);
        claim.setCustomerId(customerId);
        claim.setFechaVinculacion(LocalDateTime.now());
        return claim;
    }

    private static QrScanLog scan(Long id, Long garmentUnitId) {
        QrScanLog scan = new QrScanLog();
        scan.setId(id);
        scan.setGarmentUnitId(garmentUnitId);
        scan.setTokenConsultado("tok-" + id);
        scan.setResultado(garmentUnitId == null ? "NO_ENCONTRADO" : "AUTENTICA");
        scan.setFecha(LocalDateTime.now());
        scan.setCustomerId(42L);
        return scan;
    }

    private static GarmentUnitClientResponse garment(String estadoComercial) {
        return new GarmentUnitClientResponse(7L, 3L, 1L, 1L, null, 4, "L", "Rojo",
                "APROBADA", estadoComercial, "CLIENTE", LocalDateTime.now(), LocalDateTime.now());
    }

    private static ProductClientResponse product() {
        return new ProductClientResponse(3L, "Hoodie Rojo", "", "Hoodie", BigDecimal.valueOf(180000), "ACTIVO",
                LocalDateTime.now(), 1L, "Origen", 1L, "Cuervo", 30, "hoodie-rojo", null);
    }
}
