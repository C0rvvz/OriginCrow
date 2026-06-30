package com.origincrow.reportservice.service.impl;

import com.origincrow.reportservice.dto.ReportSummaryResponse;
import com.origincrow.reportservice.service.interfaces.ReportService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class ReportServiceImpl implements ReportService {

    @Override
    public ReportSummaryResponse getSummary() {

        return new ReportSummaryResponse(
                1L,
                new BigDecimal("120000"),
                1L,
                1L,
                1L,
                2L,
                "Resumen administrativo inicial de Origin Crow"
        );
    }
}