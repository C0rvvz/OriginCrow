package com.origincrow.authservice.service.impl;

import com.origincrow.authservice.dto.AuthResponse;
import com.origincrow.authservice.dto.LoginRequest;
import com.origincrow.authservice.dto.RegisterRequest;
import com.origincrow.authservice.entity.AppUser;
import com.origincrow.authservice.entity.Role;
import com.origincrow.authservice.entity.UserRole;
import com.origincrow.authservice.exception.EmailAlreadyExistsException;
import com.origincrow.authservice.exception.InvalidCredentialsException;
import com.origincrow.authservice.repository.AppUserRepository;
import com.origincrow.authservice.repository.RoleRepository;
import com.origincrow.authservice.repository.UserRoleRepository;
import com.origincrow.authservice.service.JwtService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private AppUserRepository appUserRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private UserRoleRepository userRoleRepository;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthServiceImpl authService;

    @Test
    @DisplayName("Debe registrar un usuario correctamente con rol CLIENTE")
    void registerShouldCreateUserWithClienteRole() {
        RegisterRequest request = buildRegisterRequest();

        Role clienteRole = buildRole();

        when(appUserRepository.existsByCorreo("cliente@origincrow.com"))
                .thenReturn(false);

        when(appUserRepository.save(any(AppUser.class)))
                .thenAnswer(invocation -> {
                    AppUser user = invocation.getArgument(0);
                    user.setId(1L);
                    return user;
                });

        when(roleRepository.findByNombre("CLIENTE"))
                .thenReturn(Optional.of(clienteRole));

        when(userRoleRepository.save(any(UserRole.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AppUser creado = authService.register(request);

        assertThat(creado).isNotNull();
        assertThat(creado.getId()).isEqualTo(1L);
        assertThat(creado.getNombre()).isEqualTo("Juan Cliente");
        assertThat(creado.getCorreo()).isEqualTo("cliente@origincrow.com");
        // la cuenta nace sin confirmar y sin sesión
        assertThat(creado.getCorreoVerificado()).isFalse();

        verify(appUserRepository).existsByCorreo("cliente@origincrow.com");
        verify(appUserRepository).save(any(AppUser.class));
        verify(roleRepository).findByNombre("CLIENTE");
        verify(userRoleRepository).save(any(UserRole.class));
        verify(jwtService, org.mockito.Mockito.never()).generateToken(any(AppUser.class), any());
    }

    @Test
    @DisplayName("Debe crear el rol CLIENTE si no existe al registrar")
    void registerShouldCreateClienteRoleWhenRoleDoesNotExist() {
        RegisterRequest request = buildRegisterRequest();

        when(appUserRepository.existsByCorreo("cliente@origincrow.com"))
                .thenReturn(false);

        when(appUserRepository.save(any(AppUser.class)))
                .thenAnswer(invocation -> {
                    AppUser user = invocation.getArgument(0);
                    user.setId(1L);
                    return user;
                });

        when(roleRepository.findByNombre("CLIENTE"))
                .thenReturn(Optional.empty());

        when(roleRepository.save(any(Role.class)))
                .thenAnswer(invocation -> {
                    Role role = invocation.getArgument(0);
                    role.setId(1L);
                    return role;
                });

        when(userRoleRepository.save(any(UserRole.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        authService.register(request);

        verify(roleRepository).save(any(Role.class));
    }

    @Test
    @DisplayName("No debe registrar usuario con correo repetido")
    void registerShouldThrowExceptionWhenEmailAlreadyExists() {
        RegisterRequest request = buildRegisterRequest();

        when(appUserRepository.existsByCorreo("cliente@origincrow.com"))
                .thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(EmailAlreadyExistsException.class)
                .hasMessageContaining("El correo ya está registrado");

        verify(appUserRepository).existsByCorreo("cliente@origincrow.com");
    }

    @Test
    @DisplayName("Debe iniciar sesión con credenciales válidas")
    void loginShouldReturnAuthResponseWhenCredentialsAreValid() {
        LoginRequest request = buildLoginRequest();
        AppUser user = buildUserWithEncryptedPassword("Password123");
        Role role = buildRole();
        UserRole userRole = buildUserRole(user, role);

        when(appUserRepository.findByCorreo("cliente@origincrow.com"))
                .thenReturn(Optional.of(user));

        when(userRoleRepository.findByUser_Id(1L))
                .thenReturn(List.of(userRole));

        when(jwtService.generateToken(user, "CLIENTE"))
                .thenReturn("jwt-token-login");

        AuthResponse response = authService.login(request);

        assertThat(response).isNotNull();
        assertThat(response.getToken()).isEqualTo("jwt-token-login");
        assertThat(response.getUserId()).isEqualTo(1L);
        assertThat(response.getNombre()).isEqualTo("Juan Cliente");
        assertThat(response.getCorreo()).isEqualTo("cliente@origincrow.com");
        assertThat(response.getRol()).isEqualTo("CLIENTE");

        verify(appUserRepository).findByCorreo("cliente@origincrow.com");
        verify(userRoleRepository).findByUser_Id(1L);
        verify(jwtService).generateToken(user, "CLIENTE");
    }

    @Test
    @DisplayName("Debe rechazar login si el correo no existe")
    void loginShouldThrowExceptionWhenEmailDoesNotExist() {
        LoginRequest request = buildLoginRequest();

        when(appUserRepository.findByCorreo("cliente@origincrow.com"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessageContaining("Correo o contraseña incorrectos");

        verify(appUserRepository).findByCorreo("cliente@origincrow.com");
    }

    @Test
    @DisplayName("Debe rechazar login si la contraseña es incorrecta")
    void loginShouldThrowExceptionWhenPasswordIsInvalid() {
        LoginRequest request = buildLoginRequest();
        request.setPassword("PasswordIncorrecta");

        AppUser user = buildUserWithEncryptedPassword("Password123");

        when(appUserRepository.findByCorreo("cliente@origincrow.com"))
                .thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessageContaining("Correo o contraseña incorrectos");

        verify(appUserRepository).findByCorreo("cliente@origincrow.com");
    }

    @Test
    @DisplayName("Debe usar rol CLIENTE por defecto si el usuario no tiene roles")
    void loginShouldUseClienteRoleWhenUserHasNoRoles() {
        LoginRequest request = buildLoginRequest();
        AppUser user = buildUserWithEncryptedPassword("Password123");

        when(appUserRepository.findByCorreo("cliente@origincrow.com"))
                .thenReturn(Optional.of(user));

        when(userRoleRepository.findByUser_Id(1L))
                .thenReturn(List.of());

        when(jwtService.generateToken(user, "CLIENTE"))
                .thenReturn("jwt-token-default-role");

        AuthResponse response = authService.login(request);

        assertThat(response.getRol()).isEqualTo("CLIENTE");
        assertThat(response.getToken()).isEqualTo("jwt-token-default-role");

        verify(userRoleRepository).findByUser_Id(1L);
        verify(jwtService).generateToken(user, "CLIENTE");
    }

    @Test
    @DisplayName("Debe rechazar login de un usuario inactivo")
    void loginShouldRejectInactiveUser() {
        LoginRequest request = buildLoginRequest();
        AppUser user = buildUserWithEncryptedPassword("Password123");
        user.setEstado("INACTIVO");

        when(appUserRepository.findByCorreo("cliente@origincrow.com"))
                .thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessageContaining("inactivo");
    }

    @Test
    @DisplayName("isUserActive distingue usuarios activos, inactivos e inexistentes")
    void isUserActiveShouldCheckEstado() {
        AppUser activo = buildUserWithEncryptedPassword("Password123");
        AppUser inactivo = buildUserWithEncryptedPassword("Password123");
        inactivo.setEstado("INACTIVO");

        when(appUserRepository.findByCorreo("activo@origincrow.com")).thenReturn(Optional.of(activo));
        when(appUserRepository.findByCorreo("inactivo@origincrow.com")).thenReturn(Optional.of(inactivo));
        when(appUserRepository.findByCorreo("nadie@origincrow.com")).thenReturn(Optional.empty());

        assertThat(authService.isUserActive("activo@origincrow.com")).isTrue();
        assertThat(authService.isUserActive("inactivo@origincrow.com")).isFalse();
        assertThat(authService.isUserActive("nadie@origincrow.com")).isFalse();
    }

    @Test
    @DisplayName("Con la contraseña correcta pero el correo sin confirmar, no entra y avisa")
    void loginSinVerificarAvisa() {
        AppUser user = new AppUser();
        user.setId(9L);
        user.setCorreo("nuevo@origincrow.com");
        user.setEstado("ACTIVO");
        user.setCorreoVerificado(false);
        user.setPasswordHash(new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().encode("Password123"));
        when(appUserRepository.findByCorreo("nuevo@origincrow.com")).thenReturn(Optional.of(user));
        LoginRequest r = new LoginRequest();
        r.setCorreo("nuevo@origincrow.com");
        r.setPassword("Password123");
        assertThatThrownBy(() -> authService.login(r))
                .isInstanceOf(com.origincrow.authservice.exception.CorreoNoVerificadoException.class);
        // con la contraseña mala no revela que la cuenta está pendiente
        r.setPassword("otra-clave-mala");
        assertThatThrownBy(() -> authService.login(r))
                .isInstanceOf(com.origincrow.authservice.exception.InvalidCredentialsException.class);
    }

    private RegisterRequest buildRegisterRequest() {
        RegisterRequest request = new RegisterRequest();
        request.setNombre("Juan Cliente");
        request.setCorreo("cliente@origincrow.com");
        request.setPassword("Password123");
        request.setFechaNacimiento(LocalDate.of(2000, 1, 1));
        request.setUbicacion("Medellín");
        return request;
    }

    private LoginRequest buildLoginRequest() {
        LoginRequest request = new LoginRequest();
        request.setCorreo("cliente@origincrow.com");
        request.setPassword("Password123");
        return request;
    }

    private AppUser buildUserWithEncryptedPassword(String rawPassword) {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

        AppUser user = new AppUser();
        user.setId(1L);
        user.setNombre("Juan Cliente");
        user.setCorreo("cliente@origincrow.com");
        user.setPasswordHash(encoder.encode(rawPassword));
        user.setFechaNacimiento(LocalDate.of(2000, 1, 1));
        user.setUbicacion("Medellín");
        user.setFechaRegistro(LocalDateTime.now());
        user.setEstado("ACTIVO");
        return user;
    }

    private Role buildRole() {
        Role role = new Role();
        role.setId(1L);
        role.setNombre("CLIENTE");
        role.setDescripcion("Usuario cliente de la plataforma");
        role.setEstado("ACTIVO");
        return role;
    }

    private UserRole buildUserRole(AppUser user, Role role) {
        UserRole userRole = new UserRole();
        userRole.setId(1L);
        userRole.setUser(user);
        userRole.setRole(role);
        userRole.setFechaAsignacion(LocalDateTime.now());
        userRole.setEstado("ACTIVO");
        return userRole;
    }

    @org.junit.jupiter.api.Test
    @org.junit.jupiter.api.DisplayName("Un token emitido antes de cambiar la clave o cerrar sesiones ya no es vigente")
    void sesionVigenteSegunFecha() {
        com.origincrow.authservice.entity.AppUser u = new com.origincrow.authservice.entity.AppUser();
        u.setCorreo("ana@correo.com");
        u.setSesionesDesde(java.time.LocalDateTime.now().minusMinutes(5));
        org.mockito.Mockito.when(appUserRepository.findByCorreo("ana@correo.com")).thenReturn(java.util.Optional.of(u));
        java.util.Date antes = java.util.Date.from(java.time.Instant.now().minusSeconds(600));
        java.util.Date despues = new java.util.Date();
        org.junit.jupiter.api.Assertions.assertFalse(authService.sesionVigente("ana@correo.com", antes));
        org.junit.jupiter.api.Assertions.assertTrue(authService.sesionVigente("ana@correo.com", despues));
        org.junit.jupiter.api.Assertions.assertFalse(authService.sesionVigente("ana@correo.com", null));
        org.junit.jupiter.api.Assertions.assertFalse(authService.sesionVigente("nadie@correo.com", despues));
    }
}
