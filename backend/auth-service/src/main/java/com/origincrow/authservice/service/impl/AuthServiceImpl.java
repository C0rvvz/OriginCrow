package com.origincrow.authservice.service.impl;

import com.origincrow.authservice.exception.EmailAlreadyExistsException;
import com.origincrow.authservice.exception.InvalidCredentialsException;
import com.origincrow.authservice.dto.AuthResponse;
import com.origincrow.authservice.dto.LoginRequest;
import com.origincrow.authservice.dto.RegisterRequest;
import com.origincrow.authservice.entity.AppUser;
import com.origincrow.authservice.entity.Role;
import com.origincrow.authservice.entity.UserRole;
import com.origincrow.authservice.repository.AppUserRepository;
import com.origincrow.authservice.repository.RoleRepository;
import com.origincrow.authservice.repository.UserRoleRepository;
import com.origincrow.authservice.service.JwtService;
import com.origincrow.authservice.service.interfaces.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;


import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final AppUserRepository appUserRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final JwtService jwtService;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Override
    public AppUser register(RegisterRequest request) {

        String correo = request.getCorreo().trim().toLowerCase(java.util.Locale.ROOT);
        if (appUserRepository.existsByCorreo(correo)) {
            throw new EmailAlreadyExistsException("El correo ya está registrado");
        }

        AppUser user = new AppUser();
        user.setNombre(request.getNombre());
        user.setCorreo(correo);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setFechaNacimiento(request.getFechaNacimiento());
        user.setUbicacion(request.getUbicacion());
        user.setFechaRegistro(LocalDateTime.now());
        user.setEstado("ACTIVO");
        user.setCorreoVerificado(false);

        AppUser savedUser = appUserRepository.save(user);

        Role clienteRole = roleRepository.findByNombre("CLIENTE")
                .orElseGet(() -> {
                    Role newRole = new Role();
                    newRole.setNombre("CLIENTE");
                    newRole.setDescripcion("Usuario cliente de la plataforma");
                    newRole.setEstado("ACTIVO");
                    return roleRepository.save(newRole);
                });

        UserRole userRole = new UserRole();
        userRole.setUser(savedUser);
        userRole.setRole(clienteRole);
        userRole.setFechaAsignacion(LocalDateTime.now());
        userRole.setEstado("ACTIVO");

        userRoleRepository.save(userRole);

        return savedUser;
    }

    @Override
    public AuthResponse login(LoginRequest request) {

        AppUser user = appUserRepository.findByCorreo(request.getCorreo())
                .orElseThrow(() -> new InvalidCredentialsException("Correo o contraseña incorrectos"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new InvalidCredentialsException("Correo o contraseña incorrectos");
        }

        if ("INACTIVO".equalsIgnoreCase(user.getEstado())) {
            throw new InvalidCredentialsException("El usuario está inactivo. Contacte al administrador");
        }

        // solo se avisa después de comprobar la contraseña, para no revelar qué correos existen
        if (Boolean.FALSE.equals(user.getCorreoVerificado())) {
            throw new com.origincrow.authservice.exception.CorreoNoVerificadoException(user.getCorreo());
        }

        String rol = userRoleRepository.findByUser_Id(user.getId())
                .stream()
                .findFirst()
                .map(userRole -> userRole.getRole().getNombre())
                .orElse("CLIENTE");

        String token = jwtService.generateToken(user, rol);

        return new AuthResponse(
                token,
                user.getId(),
                user.getNombre(),
                user.getCorreo(),
                rol
        );
    }

    @Override
    public boolean isUserActive(String correo) {
        return appUserRepository.findByCorreo(correo)
                .map(user -> !"INACTIVO".equalsIgnoreCase(user.getEstado()))
                .orElse(false);
    }

    @Override
    public boolean sesionVigente(String correo, java.util.Date emitido) {
        return emitido != null && appUserRepository.findByCorreo(correo)
                .map(user -> {
                    LocalDateTime desde = user.getSesionesDesde() != null ? user.getSesionesDesde() : user.getPasswordCambiada();
                    return desde == null || !emitido.toInstant().isBefore(
                            desde.atZone(java.time.ZoneId.systemDefault()).toInstant().truncatedTo(java.time.temporal.ChronoUnit.SECONDS));
                })
                .orElse(false);
    }
}
