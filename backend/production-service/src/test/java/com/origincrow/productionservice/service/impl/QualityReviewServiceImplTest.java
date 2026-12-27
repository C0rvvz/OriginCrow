package com.origincrow.productionservice.service.impl;

import com.origincrow.productionservice.client.GarmentStatusClient;
import com.origincrow.productionservice.client.GarmentStatusResponse;
import com.origincrow.productionservice.dto.QualityReviewRequest;
import com.origincrow.productionservice.dto.QualityReviewResponse;
import com.origincrow.productionservice.entity.QualityReview;
import com.origincrow.productionservice.exception.BusinessException;
import com.origincrow.productionservice.repository.QualityReviewRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QualityReviewServiceImplTest {

    @Mock
    private QualityReviewRepository qualityReviewRepository;

    @Mock
    private GarmentStatusClient garmentStatusClient;

    @InjectMocks
    private QualityReviewServiceImpl qualityReviewService;

    private QualityReviewRequest request(boolean estampadoCorrecto, String observacion) {
        return new QualityReviewRequest(3L, true, true, true, estampadoCorrecto, true, true, observacion);
    }

    private void garmentIs(String estadoProduccion) {
        when(garmentStatusClient.getGarment(3L))
                .thenReturn(new GarmentStatusResponse(3L, estadoProduccion, "NO_DISPONIBLE", "PRODUCCION"));
    }

    private void saveReturnsArgument() {
        when(qualityReviewRepository.save(any(QualityReview.class))).thenAnswer(invocation -> {
            QualityReview review = invocation.getArgument(0);
            review.setId(11L);
            return review;
        });
    }

    @Test
    @DisplayName("Aprueba la prenda cuando todos los puntos son correctos")
    void approvesWhenAllChecksPass() {
        garmentIs("EN_CALIDAD");
        saveReturnsArgument();

        QualityReviewResponse response = qualityReviewService.createReview(request(true, null), 4L);

        assertThat(response.resultado()).isEqualTo("APROBADA");
        assertThat(response.revisorId()).isEqualTo(4L);
        verify(garmentStatusClient).updateProductionStatus(3L, "APROBADA");
    }

    @Test
    @DisplayName("Rechaza la prenda si un punto falla y guarda la observación")
    void rejectsWhenACheckFails() {
        garmentIs("EN_CALIDAD");
        saveReturnsArgument();

        QualityReviewResponse response = qualityReviewService.createReview(request(false, "  Estampado corrido  "), 4L);

        assertThat(response.resultado()).isEqualTo("RECHAZADA");
        assertThat(response.observacion()).isEqualTo("Estampado corrido");
        verify(garmentStatusClient).updateProductionStatus(3L, "RECHAZADA");
    }

    @Test
    @DisplayName("Exige observación al rechazar")
    void requiresObservationOnRejection() {
        garmentIs("EN_CALIDAD");

        assertThatThrownBy(() -> qualityReviewService.createReview(request(false, " "), 4L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("observación");

        verify(qualityReviewRepository, never()).save(any(QualityReview.class));
    }

    @Test
    @DisplayName("Solo revisa prendas que están en control de calidad")
    void requiresGarmentInQuality() {
        garmentIs("EN_PRODUCCION");

        assertThatThrownBy(() -> qualityReviewService.createReview(request(true, null), 4L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Finalice primero");

        verify(garmentStatusClient, never()).updateProductionStatus(anyLong(), anyString());
    }

    @Test
    @DisplayName("Consulta revisiones")
    void listsReviews() {
        QualityReview review = new QualityReview();
        review.setId(1L);
        review.setGarmentUnitId(3L);
        review.setResultado("APROBADA");
        review.setFechaRevision(LocalDateTime.now());

        when(qualityReviewRepository.findAll()).thenReturn(List.of(review));
        when(qualityReviewRepository.findByGarmentUnitIdOrderByFechaRevisionDesc(3L)).thenReturn(List.of(review));

        assertThat(qualityReviewService.getAllReviews()).hasSize(1);
        assertThat(qualityReviewService.getReviewsByGarmentUnit(3L).get(0).resultado()).isEqualTo("APROBADA");
    }
}
