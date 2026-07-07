package com.origincrow.reportservice.controller;

import com.origincrow.reportservice.dto.*;
import com.origincrow.reportservice.service.interfaces.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/sales-by-channel")
    public ResponseEntity<List<SalesByChannelResponse>> getSalesByChannel() {
        List<SalesByChannelResponse> response = reportService.getSalesByChannel();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/garments-by-production-status")
    public ResponseEntity<List<GarmentStatusReportResponse>> getGarmentsByProductionStatus() {
        List<GarmentStatusReportResponse> response = reportService.getGarmentsByProductionStatus();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/customers-general")
    public ResponseEntity<CustomerGeneralReportResponse> getCustomersGeneralReport() {
        CustomerGeneralReportResponse response = reportService.getCustomersGeneralReport();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/customer-profile/{customerId}")
    public ResponseEntity<CustomerProfileResponse> getCustomerProfile(@PathVariable Long customerId) {
        CustomerProfileResponse response = reportService.getCustomerProfile(customerId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/summary")
    public ResponseEntity<ReportSummaryResponse> getSummary() {
        ReportSummaryResponse response = reportService.getSummary();
        return ResponseEntity.ok(response);
    }
}