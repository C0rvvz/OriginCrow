package com.origincrow.reportservice.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class QrTokenReportItem {

    private Long id;

    private Long garmentUnitId;

    private String token;

    private String urlPublica;

    private String estado;

    private LocalDateTime fechaCreacion;

    private LocalDateTime fechaUltimoEscaneo;

    private Integer cantidadEscaneos;
}