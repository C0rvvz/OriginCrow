package com.origincrow.productionservice.service.impl;

import com.origincrow.productionservice.client.GarmentStatusClient;
import com.origincrow.productionservice.client.GarmentStatusResponse;
import com.origincrow.productionservice.dto.QualityReviewRequest;
import com.origincrow.productionservice.dto.QualityReviewResponse;
import com.origincrow.productionservice.entity.QualityReview;
import com.origincrow.productionservice.exception.BusinessException;
import com.origincrow.productionservice.repository.QualityReviewRepository;
import com.origincrow.productionservice.service.interfaces.QualityReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Control de calidad (HU15). Solo revisa prendas en EN_CALIDAD; si algún punto falla,
 * la prenda se rechaza y la observación es obligatoria.
 */
@Service
@RequiredArgsConstructor
public class QualityReviewServiceImpl implements QualityReviewService {

    static final String EN_CALIDAD = "EN_CALIDAD";
    static final String APROBADA = "APROBADA";
    static final String RECHAZADA = "RECHAZADA";

    private final QualityReviewRepository qualityReviewRepository;
    private final GarmentStatusClient garmentStatusClient;

    @Override
    @Transactional
    public QualityReviewResponse createReview(QualityReviewRequest request, Long revisorId) {

        GarmentStatusResponse garment = garmentStatusClient.getGarment(request.garmentUnitId());

        if (!EN_CALIDAD.equals(garment.estadoProduccion())) {
            throw new BusinessException("La prenda no está en control de calidad (estado: "
                    + garment.estadoProduccion() + "). Finalice primero su producción");
        }

        boolean aprobada = request.allChecksPassed();
        String observacion = request.observacion() == null ? null : request.observacion().trim();

        if (!aprobada && (observacion == null || observacion.isEmpty())) {
            throw new BusinessException("Debe registrar una observación al rechazar la prenda");
        }

        QualityReview review = new QualityReview();
        review.setGarmentUnitId(request.garmentUnitId());
        review.setResultado(aprobada ? APROBADA : RECHAZADA);
        review.setTallaCorrecta(request.tallaCorrecta());
        review.setColorCorrecto(request.colorCorrecto());
        review.setDisenoCorrecto(request.disenoCorrecto());
        review.setEstampadoCorrecto(request.estampadoCorrecto());
        review.setAcabadoCorrecto(request.acabadoCorrecto());
        review.setQrFunciona(request.qrFunciona());
        review.setObservacion(observacion);
        review.setRevisorId(revisorId);
        review.setFechaRevision(LocalDateTime.now());

        // Se guarda primero dentro de la transacción: si garment-service rechaza el cambio,
        // la excepción deshace también la revisión y no quedan datos inconsistentes.
        QualityReview saved = qualityReviewRepository.save(review);

        garmentStatusClient.updateProductionStatus(request.garmentUnitId(), saved.getResultado());

        return mapToResponse(saved);
    }

    @Override
    public List<QualityReviewResponse> getAllReviews() {
        return qualityReviewRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public List<QualityReviewResponse> getReviewsByGarmentUnit(Long garmentUnitId) {
        return qualityReviewRepository.findByGarmentUnitIdOrderByFechaRevisionDesc(garmentUnitId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private QualityReviewResponse mapToResponse(QualityReview review) {
        return new QualityReviewResponse(
                review.getId(),
                review.getGarmentUnitId(),
                review.getResultado(),
                review.getTallaCorrecta(),
                review.getColorCorrecto(),
                review.getDisenoCorrecto(),
                review.getEstampadoCorrecto(),
                review.getAcabadoCorrecto(),
                review.getQrFunciona(),
                review.getObservacion(),
                review.getRevisorId(),
                review.getFechaRevision()
        );
    }
}
