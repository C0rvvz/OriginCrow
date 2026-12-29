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
import com.origincrow.authservice.service.interfaces.UserAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Gestión de usuarios y roles por parte del administrador de marca.
 * Un empleado se crea directamente con su rol; un cliente registrado
 * también puede pasar a ser empleado cambiándole el rol.
 */
@Service
@RequiredArgsConstructor
public class UserAdminServiceImpl implements UserAdminService {

    private static final String ACTIVO = "ACTIVO";
    private static final String INACTIVO = "INACTIVO";

    private final AppUserRepository appUserRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Override
    public List<UserSummaryResponse> listUsers() {
        return appUserRepository.findAll()
                .stream()
                .sorted(Comparator.comparing(AppUser::getId))
                .map(this::toSummary)
                .toList();
    }

    @Override
    @Transactional
    public UserSummaryResponse createEmployee(CreateEmployeeRequest request) {
        String rol = normalizeRole(request.rol());

        if (RoleNames.CLIENTE.equals(rol)) {
            throw new BusinessException("Los clientes se registran desde la página pública");
        }

        if (appUserRepository.existsByCorreo(request.correo())) {
            throw new EmailAlreadyExistsException("El correo ya está registrado");
        }

        Role role = findRole(rol);

        AppUser user = new AppUser();
        user.setNombre(request.nombre());
        user.setCorreo(request.correo());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFechaRegistro(LocalDateTime.now());
        user.setEstado(ACTIVO);
        AppUser savedUser = appUserRepository.save(user);

        UserRole userRole = new UserRole();
        userRole.setUser(savedUser);
        userRole.setRole(role);
        userRole.setFechaAsignacion(LocalDateTime.now());
        userRole.setEstado(ACTIVO);
        userRoleRepository.save(userRole);

        return new UserSummaryResponse(
                savedUser.getId(),
                savedUser.getNombre(),
                savedUser.getCorreo(),
                role.getNombre(),
                savedUser.getEstado(),
                savedUser.getFechaRegistro()
        );
    }

    @Override
    @Transactional
    public UserSummaryResponse updateRole(Long userId, String rol, String currentAdminEmail) {
        AppUser user = findUser(userId);
        String newRole = normalizeRole(rol);

        if (user.getEliminada() != null) {
            throw new BusinessException("Esta cuenta la eliminó su titular y no se puede cambiar");
        }

        if (user.getCorreo().equalsIgnoreCase(currentAdminEmail) && !RoleNames.ADMINISTRADOR.equals(newRole)) {
            throw new BusinessException("No puede quitarse a sí mismo el rol de administrador");
        }

        Role role = findRole(newRole);

        List<UserRole> currentRoles = userRoleRepository.findByUser_Id(userId);
        UserRole userRole = currentRoles.isEmpty() ? new UserRole() : currentRoles.get(0);
        userRole.setUser(user);
        userRole.setRole(role);
        userRole.setFechaAsignacion(LocalDateTime.now());
        userRole.setEstado(ACTIVO);
        userRoleRepository.save(userRole);

        return toSummary(user);
    }

    @Override
    @Transactional
    public UserSummaryResponse updateStatus(Long userId, String estado, String currentAdminEmail) {
        AppUser user = findUser(userId);

        if (user.getEliminada() != null) {
            throw new BusinessException("Esta cuenta la eliminó su titular y no se puede reactivar");
        }

        if (user.getCorreo().equalsIgnoreCase(currentAdminEmail) && INACTIVO.equals(estado)) {
            throw new BusinessException("No puede desactivar su propia cuenta");
        }

        user.setEstado(estado);
        appUserRepository.save(user);

        return toSummary(user);
    }

    private AppUser findUser(Long userId) {
        return appUserRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
    }

    private Role findRole(String rol) {
        if (!RoleNames.ALL.containsKey(rol)) {
            throw new BusinessException("Rol no válido: " + rol);
        }

        return roleRepository.findByNombre(rol)
                .orElseThrow(() -> new ResourceNotFoundException("El rol " + rol + " no existe"));
    }

    private String normalizeRole(String rol) {
        return rol == null ? "" : rol.trim().toUpperCase(Locale.ROOT);
    }

    private UserSummaryResponse toSummary(AppUser user) {
        String rol = userRoleRepository.findByUser_Id(user.getId())
                .stream()
                .findFirst()
                .map(userRole -> userRole.getRole().getNombre())
                .orElse(RoleNames.CLIENTE);

        return new UserSummaryResponse(
                user.getId(),
                user.getNombre(),
                user.getCorreo(),
                rol,
                user.getEstado(),
                user.getFechaRegistro()
        );
    }
}
