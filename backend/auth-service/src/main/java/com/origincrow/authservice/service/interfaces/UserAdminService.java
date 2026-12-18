package com.origincrow.authservice.service.interfaces;

import com.origincrow.authservice.dto.CreateEmployeeRequest;
import com.origincrow.authservice.dto.UserSummaryResponse;

import java.util.List;

public interface UserAdminService {

    List<UserSummaryResponse> listUsers();

    UserSummaryResponse createEmployee(CreateEmployeeRequest request);

    UserSummaryResponse updateRole(Long userId, String rol, String currentAdminEmail);

    UserSummaryResponse updateStatus(Long userId, String estado, String currentAdminEmail);
}
