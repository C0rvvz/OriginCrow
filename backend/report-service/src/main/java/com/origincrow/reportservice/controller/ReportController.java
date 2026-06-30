package com.origincrow.reportservice.controller;

import com.origincrow.reportservice.dto.ReportSummaryResponse;
import com.origincrow.reportservice.service.interfaces.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/summary")
    public ResponseEntity<ReportSummaryResponse> getSummary() {
        ReportSummaryResponse response = reportService.getSummary();
        return ResponseEntity.ok(response);
    }
}