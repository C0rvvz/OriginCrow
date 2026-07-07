package com.origincrow.reportservice.dto;

import java.time.LocalDateTime;

public class GarmentUnitReportItem {

    private Long id;
    private Long productId;
    private Long collectionId;
    private Long productionBatchId;
    private Long designId;
    private Integer numeroEdicion;
    private String talla;
    private String color;
    private String estadoProduccion;
    private String estadoComercial;
    private String ubicacionActual;
    private LocalDateTime fechaCreacion;
    private LocalDateTime fechaActualizacion;

    public Long getId() {
        return id;
    }

    public Long getProductId() {
        return productId;
    }

    public Long getCollectionId() {
        return collectionId;
    }

    public Long getProductionBatchId() {
        return productionBatchId;
    }

    public Long getDesignId() {
        return designId;
    }

    public Integer getNumeroEdicion() {
        return numeroEdicion;
    }

    public String getTalla() {
        return talla;
    }

    public String getColor() {
        return color;
    }

    public String getEstadoProduccion() {
        return estadoProduccion;
    }

    public String getEstadoComercial() {
        return estadoComercial;
    }

    public String getUbicacionActual() {
        return ubicacionActual;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public LocalDateTime getFechaActualizacion() {
        return fechaActualizacion;
    }
}