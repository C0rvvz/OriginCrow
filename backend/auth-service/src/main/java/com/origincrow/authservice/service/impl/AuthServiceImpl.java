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
    public AuthResponse register(RegisterRequest request) {

        if (appUserRepository.existsByCorreo(request.getCorreo())) {
            throw new EmailAlreadyExistsException("El correo ya está registrado");
        }

        AppUser user = new AppUser();
        user.setNombre(request.getNombre());
        user.setCorreo(request.getCorreo());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setFechaNacimiento(request.getFechaNacimiento());
        user.setUbicacion(request.getUbicacion());
        user.setFechaRegistro(LocalDateTime.now());
        user.setEstado("ACTIVO");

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

        String token = jwtService.generateToken(savedUser, clienteRole.getNombre());

        return new AuthResponse(
                token,
                savedUser.getId(),
                savedUser.getNombre(),
                savedUser.getCorreo(),
                clienteRole.getNombre()
        );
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
}
