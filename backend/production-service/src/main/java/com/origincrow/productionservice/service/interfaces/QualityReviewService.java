package com.origincrow.productionservice.service.interfaces;

import com.origincrow.productionservice.dto.QualityReviewRequest;
import com.origincrow.productionservice.dto.QualityReviewResponse;

import java.util.List;

public interface QualityReviewService {

    QualityReviewResponse createReview(QualityReviewRequest request, Long revisorId);

    List<QualityReviewResponse> getAllReviews();

    List<QualityReviewResponse> getReviewsByGarmentUnit(Long garmentUnitId);
}
