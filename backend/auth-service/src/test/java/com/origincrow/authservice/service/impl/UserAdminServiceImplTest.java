package com.origincrow.authservice.service.impl;

import com.origincrow.authservice.config.RoleNames;
import com.origincrow.authservice.dto.CreateEmployeeRequest;
import com.origincrow.authservice.dto.UserSummaryResponse;
import com.origincrow.authservice.entity.AppUser;
import com.origincrow.authservice.entity.Role;
import com.origincrow.authservice.entity.UserRole;
import com.origincrow.authservice.exception.BusinessException;
import com.origincrow.authservice.exception.EmailAlreadyExistsException;
import com.origincrow.authservice.exception.ResourceNotFoundException;
import com.origincrow.authservice.repository.AppUserRepository;
import com.origincrow.authservice.repository.RoleRepository;
import com.origincrow.authservice.repository.UserRoleRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserAdminServiceImplTest {

    @Mock
    private AppUserRepository appUserRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private UserRoleRepository userRoleRepository;

    @InjectMocks
    private UserAdminServiceImpl service;

    private AppUser user(Long id, String correo) {
        AppUser user = new AppUser();
        user.setId(id);
        user.setNombre("Usuario " + id);
        user.setCorreo(correo);
        user.setEstado("ACTIVO");
        user.setFechaRegistro(LocalDateTime.now());
        return user;
    }

    private Role role(String nombre) {
        return new Role(1L, nombre, "desc", "ACTIVO");
    }

    private UserRole userRole(AppUser user, Role role) {
        return new UserRole(10L, user, role, LocalDateTime.now(), "ACTIVO");
    }

    @Test
    @DisplayName("Lista usuarios con su rol")
    void listUsersIncludesRole() {
        AppUser cliente = user(1L, "cliente@correo.com");
        when(appUserRepository.findAll()).thenReturn(List.of(cliente));
        when(userRoleRepository.findByUser_Id(1L)).thenReturn(List.of(userRole(cliente, role(RoleNames.CLIENTE))));

        List<UserSummaryResponse> users = service.listUsers();

        assertThat(users).hasSize(1);
        assertThat(users.get(0).rol()).isEqualTo(RoleNames.CLIENTE);
    }

    @Test
    @DisplayName("Crea un empleado con el rol indicado")
    void createEmployeeAssignsRole() {
        when(appUserRepository.existsByCorreo("prod@origincrow.co")).thenReturn(false);
        when(roleRepository.findByNombre(RoleNames.PRODUCCION)).thenReturn(Optional.of(role(RoleNames.PRODUCCION)));
        when(appUserRepository.save(any(AppUser.class))).thenAnswer(invocation -> {
            AppUser saved = invocation.getArgument(0);
            saved.setId(5L);
            return saved;
        });

        UserSummaryResponse response = service.createEmployee(
                new CreateEmployeeRequest("Cristian", "prod@origincrow.co", "Clave12345", "produccion"));

        assertThat(response.id()).isEqualTo(5L);
        assertThat(response.rol()).isEqualTo(RoleNames.PRODUCCION);
        verify(userRoleRepository).save(any(UserRole.class));
    }

    @Test
    @DisplayName("No permite crear clientes desde el panel interno")
    void createEmployeeRejectsClienteRole() {
        assertThatThrownBy(() -> service.createEmployee(
                new CreateEmployeeRequest("X", "x@correo.com", "Clave12345", "CLIENTE")))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("No permite correos repetidos ni roles inexistentes")
    void createEmployeeValidations() {
        when(appUserRepository.existsByCorreo("repetido@origincrow.co")).thenReturn(true);

        assertThatThrownBy(() -> service.createEmployee(
                new CreateEmployeeRequest("X", "repetido@origincrow.co", "Clave12345", "CALIDAD")))
                .isInstanceOf(EmailAlreadyExistsException.class);

        when(appUserRepository.existsByCorreo("nuevo@origincrow.co")).thenReturn(false);

        assertThatThrownBy(() -> service.createEmployee(
                new CreateEmployeeRequest("X", "nuevo@origincrow.co", "Clave12345", "SUPERUSUARIO")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Rol no válido");
    }

    @Test
    @DisplayName("Cambia el rol de un usuario existente")
    void updateRoleChangesExistingRole() {
        AppUser cliente = user(3L, "cliente@correo.com");
        UserRole current = userRole(cliente, role(RoleNames.CLIENTE));
        when(appUserRepository.findById(3L)).thenReturn(Optional.of(cliente));
        when(roleRepository.findByNombre(RoleNames.TIENDA_FISICA)).thenReturn(Optional.of(role(RoleNames.TIENDA_FISICA)));
        when(userRoleRepository.findByUser_Id(3L)).thenReturn(List.of(current));

        service.updateRole(3L, "TIENDA_FISICA", "admin@origincrow.co");

        ArgumentCaptor<UserRole> captor = ArgumentCaptor.forClass(UserRole.class);
        verify(userRoleRepository).save(captor.capture());
        assertThat(captor.getValue().getId()).isEqualTo(10L);
        assertThat(captor.getValue().getRole().getNombre()).isEqualTo(RoleNames.TIENDA_FISICA);
    }

    @Test
    @DisplayName("El administrador no puede quitarse su propio rol ni desactivarse")
    void adminCannotLockHimselfOut() {
        AppUser admin = user(1L, "admin@origincrow.co");
        when(appUserRepository.findById(1L)).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> service.updateRole(1L, "CLIENTE", "admin@origincrow.co"))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.updateStatus(1L, "INACTIVO", "admin@origincrow.co"))
                .isInstanceOf(BusinessException.class);
        verify(appUserRepository, never()).save(any(AppUser.class));
    }

    @Test
    @DisplayName("Desactiva a otro usuario")
    void updateStatusDeactivatesUser() {
        AppUser empleado = user(4L, "calidad@origincrow.co");
        when(appUserRepository.findById(4L)).thenReturn(Optional.of(empleado));
        when(userRoleRepository.findByUser_Id(4L)).thenReturn(List.of());

        UserSummaryResponse response = service.updateStatus(4L, "INACTIVO", "admin@origincrow.co");

        assertThat(response.estado()).isEqualTo("INACTIVO");
        verify(appUserRepository).save(empleado);
    }

    @Test
    @DisplayName("Usuario inexistente responde no encontrado")
    void missingUserThrowsNotFound() {
        when(appUserRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateStatus(99L, "ACTIVO", "admin@origincrow.co"))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
