package com.origincrow.catalogservice.service.interfaces;

import com.origincrow.catalogservice.dto.DesignRequest;
import com.origincrow.catalogservice.dto.DesignResponse;

import java.util.List;

public interface DesignService {

    DesignResponse createDesign(DesignRequest request);

    List<DesignResponse> getAllDesigns();

    DesignResponse getDesignById(Long id);

    List<DesignResponse> getDesignsByCollection(Long collectionId);

    /** Guarda los cambios del estudio. Un diseño aprobado con productos no se puede editar. */
    DesignResponse updateDesign(Long id, DesignRequest request);

    DesignResponse changeState(Long id, String estado, String rolUsuario);

    /** Borra un diseño que no tenga productos de la tienda. */
    void deleteDesign(Long id);
}
