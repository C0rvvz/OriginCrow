package com.origincrow.authservice.service.interfaces;

import com.origincrow.authservice.dto.AuthResponse;
import com.origincrow.authservice.dto.LoginRequest;
import com.origincrow.authservice.dto.RegisterRequest;

public interface AuthService {

    /** Crea la cuenta de cliente sin sesión: primero debe confirmar su correo. */
    com.origincrow.authservice.entity.AppUser register(RegisterRequest request);

    AuthResponse login(LoginRequest request);

    boolean isUserActive(String correo);

    /** false si la contraseña cambió después de que se emitió el token. */
    boolean sesionVigente(String correo, java.util.Date emitido);
}
