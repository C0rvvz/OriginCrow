package com.origincrow.authservice.config;

import com.origincrow.authservice.entity.AppUser;
import com.origincrow.authservice.entity.Role;
import com.origincrow.authservice.entity.UserRole;
import com.origincrow.authservice.repository.AppUserRepository;
import com.origincrow.authservice.repository.RoleRepository;
import com.origincrow.authservice.repository.UserRoleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DataInitializerTest {

    private RoleRepository roleRepository;
    private AppUserRepository appUserRepository;
    private UserRoleRepository userRoleRepository;

    @BeforeEach
    void setUp() {
        roleRepository = mock(RoleRepository.class);
        appUserRepository = mock(AppUserRepository.class);
        userRoleRepository = mock(UserRoleRepository.class);
    }

    private DataInitializer initializer(String email, String password) {
        return new DataInitializer(roleRepository, appUserRepository, userRoleRepository,
                email, password, "Admin Origin");
    }

    @Test
    @DisplayName("Crea los cinco roles del sistema cuando no existen")
    void createsMissingRoles() {
        when(roleRepository.findByNombre(anyString())).thenReturn(Optional.empty());

        initializer("", "").ensureRoles();

        verify(roleRepository, times(RoleNames.ALL.size())).save(any(Role.class));
    }

    @Test
    @DisplayName("No crea administrador si faltan las variables de entorno")
    void skipsAdminWithoutEnv() {
        initializer("", "").ensureInitialAdmin();

        verify(appUserRepository, never()).save(any(AppUser.class));
    }

    @Test
    @DisplayName("No crea administrador con contraseña corta")
    void skipsAdminWithShortPassword() {
        initializer("admin@origincrow.co", "corta").ensureInitialAdmin();

        verify(appUserRepository, never()).save(any(AppUser.class));
    }

    @Test
    @DisplayName("No duplica el administrador si el correo ya existe")
    void skipsExistingAdmin() {
        when(appUserRepository.existsByCorreo("admin@origincrow.co")).thenReturn(true);

        initializer("admin@origincrow.co", "ContrasenaSegura2026").ensureInitialAdmin();

        verify(appUserRepository, never()).save(any(AppUser.class));
    }

    @Test
    @DisplayName("Crea el administrador inicial con rol ADMINISTRADOR y contraseña cifrada")
    void createsInitialAdmin() {
        Role adminRole = new Role(2L, RoleNames.ADMINISTRADOR, "Administrador de marca", "ACTIVO");
        when(appUserRepository.existsByCorreo("admin@origincrow.co")).thenReturn(false);
        when(roleRepository.findByNombre(RoleNames.ADMINISTRADOR)).thenReturn(Optional.of(adminRole));
        when(appUserRepository.save(any(AppUser.class))).thenAnswer(invocation -> {
            AppUser user = invocation.getArgument(0);
            user.setId(1L);
            return user;
        });

        initializer("admin@origincrow.co", "ContrasenaSegura2026").ensureInitialAdmin();

        ArgumentCaptor<AppUser> userCaptor = ArgumentCaptor.forClass(AppUser.class);
        verify(appUserRepository).save(userCaptor.capture());
        assertThat(userCaptor.getValue().getPasswordHash()).isNotEqualTo("ContrasenaSegura2026").startsWith("$2");

        ArgumentCaptor<UserRole> roleCaptor = ArgumentCaptor.forClass(UserRole.class);
        verify(userRoleRepository).save(roleCaptor.capture());
        assertThat(roleCaptor.getValue().getRole().getNombre()).isEqualTo(RoleNames.ADMINISTRADOR);
    }
}
