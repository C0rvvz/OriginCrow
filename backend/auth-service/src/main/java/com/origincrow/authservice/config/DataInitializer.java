package com.origincrow.authservice.config;

import com.origincrow.authservice.entity.AppUser;
import com.origincrow.authservice.entity.Role;
import com.origincrow.authservice.entity.UserRole;
import com.origincrow.authservice.repository.AppUserRepository;
import com.origincrow.authservice.repository.RoleRepository;
import com.origincrow.authservice.repository.UserRoleRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Al arrancar:
 * 1. Crea los roles del sistema si no existen.
 * 2. Crea el primer administrador con ADMIN_EMAIL / ADMIN_PASSWORD (variables de entorno)
 *    si ese correo todavía no está registrado. Sin esas variables no crea nada.
 */
@Slf4j
@Component
public class DataInitializer implements ApplicationRunner {

    private static final int MIN_ADMIN_PASSWORD_LENGTH = 12;

    private final RoleRepository roleRepository;
    private final AppUserRepository appUserRepository;
    private final UserRoleRepository userRoleRepository;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private final String adminEmail;
    private final String adminPassword;
    private final String adminNombre;

    public DataInitializer(
            RoleRepository roleRepository,
            AppUserRepository appUserRepository,
            UserRoleRepository userRoleRepository,
            @Value("${app.admin.email:}") String adminEmail,
            @Value("${app.admin.password:}") String adminPassword,
            @Value("${app.admin.nombre:Administrador Origin Crow}") String adminNombre
    ) {
        this.roleRepository = roleRepository;
        this.appUserRepository = appUserRepository;
        this.userRoleRepository = userRoleRepository;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
        this.adminNombre = adminNombre;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        ensureRoles();
        ensureInitialAdmin();
    }

    void ensureRoles() {
        RoleNames.ALL.forEach((nombre, descripcion) -> {
            if (roleRepository.findByNombre(nombre).isEmpty()) {
                Role role = new Role();
                role.setNombre(nombre);
                role.setDescripcion(descripcion);
                role.setEstado("ACTIVO");
                roleRepository.save(role);
                log.info("Rol creado: {}", nombre);
            }
        });
    }

    void ensureInitialAdmin() {
        if (adminEmail == null || adminEmail.isBlank() || adminPassword == null || adminPassword.isBlank()) {
            log.warn("ADMIN_EMAIL o ADMIN_PASSWORD no están definidos: no se crea administrador inicial");
            return;
        }

        if (adminPassword.length() < MIN_ADMIN_PASSWORD_LENGTH) {
            log.warn("ADMIN_PASSWORD debe tener al menos {} caracteres: no se crea administrador inicial",
                    MIN_ADMIN_PASSWORD_LENGTH);
            return;
        }

        if (appUserRepository.existsByCorreo(adminEmail)) {
            return;
        }

        Role adminRole = roleRepository.findByNombre(RoleNames.ADMINISTRADOR)
                .orElseThrow(() -> new IllegalStateException("No existe el rol ADMINISTRADOR"));

        AppUser admin = new AppUser();
        admin.setNombre(adminNombre);
        admin.setCorreo(adminEmail);
        admin.setPasswordHash(passwordEncoder.encode(adminPassword));
        admin.setFechaRegistro(LocalDateTime.now());
        admin.setEstado("ACTIVO");
        AppUser savedAdmin = appUserRepository.save(admin);

        UserRole userRole = new UserRole();
        userRole.setUser(savedAdmin);
        userRole.setRole(adminRole);
        userRole.setFechaAsignacion(LocalDateTime.now());
        userRole.setEstado("ACTIVO");
        userRoleRepository.save(userRole);

        log.info("Administrador inicial creado: {}", adminEmail);
    }
}
