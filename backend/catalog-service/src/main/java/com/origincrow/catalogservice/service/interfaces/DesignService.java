package com.origincrow.catalogservice.service.interfaces;

import com.origincrow.catalogservice.dto.DesignRequest;
import com.origincrow.catalogservice.dto.DesignResponse;

import java.util.List;

public interface DesignService {

    DesignResponse createDesign(DesignRequest request);

    List<DesignResponse> getAllDesigns();

    DesignResponse getDesignById(Long id);

    List<DesignResponse> getDesignsByCollection(Long collectionId);
}