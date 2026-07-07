package com.origincrow.reportservice.service.interfaces;

import com.origincrow.reportservice.dto.*;

import java.util.List;

public interface ReportService {

    ReportSummaryResponse getSummary();

    List<SalesByChannelResponse> getSalesByChannel();

    List<GarmentStatusReportResponse> getGarmentsByProductionStatus();

    CustomerGeneralReportResponse getCustomersGeneralReport();

    CustomerProfileResponse getCustomerProfile(Long customerId);
}