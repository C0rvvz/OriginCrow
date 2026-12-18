package com.origincrow.authservice.dto;

import jakarta.validation.constraints.NotBlank;

public record UpdateRoleRequest(
        @NotBlank(message = "El rol es obligatorio")
        String rol
) {
}
