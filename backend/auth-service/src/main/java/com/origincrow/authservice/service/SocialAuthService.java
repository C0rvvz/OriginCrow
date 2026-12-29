package com.origincrow.authservice.service;

import com.origincrow.authservice.dto.AuthResponse;
import com.origincrow.authservice.entity.AppUser;
import com.origincrow.authservice.entity.Role;
import com.origincrow.authservice.entity.UserRole;
import com.origincrow.authservice.exception.InvalidCredentialsException;
import com.origincrow.authservice.repository.AppUserRepository;
import com.origincrow.authservice.repository.RoleRepository;
import com.origincrow.authservice.repository.UserRoleRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Inicio de sesión con Google y Facebook.
 * El navegador recibe un token del proveedor; aquí se verifica directamente con Google o Facebook
 * y, si es válido, se entra con la cuenta de ese correo (o se crea como CLIENTE).
 * Las cuentas del equipo (administrador, producción, etc.) solo entran con contraseña.
 */
@Service
public class SocialAuthService {

    private static final Set<String> EMISORES_GOOGLE = Set.of("accounts.google.com", "https://accounts.google.com");
    private static final String CLIENTE = "CLIENTE";

    private final AppUserRepository usuarios;
    private final RoleRepository roles;
    private final UserRoleRepository usuarioRoles;
    private final JwtService jwtService;
    private final RestClient http;
    private final String googleClientId;
    private final String facebookAppId;
    private final String facebookAppSecret;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final SecureRandom azar = new SecureRandom();

    public SocialAuthService(AppUserRepository usuarios, RoleRepository roles, UserRoleRepository usuarioRoles, JwtService jwtService,
                             @Value("${app.social.google-client-id:}") String googleClientId,
                             @Value("${app.social.facebook-app-id:}") String facebookAppId,
                             @Value("${app.social.facebook-app-secret:}") String facebookAppSecret) {
        this.usuarios = usuarios;
        this.roles = roles;
        this.usuarioRoles = usuarioRoles;
        this.jwtService = jwtService;
        this.http = RestClient.create();
        this.googleClientId = googleClientId.trim();
        this.facebookAppId = facebookAppId.trim();
        this.facebookAppSecret = facebookAppSecret.trim();
    }

    /** Lo que el navegador necesita para mostrar los botones (nunca incluye el secreto de Facebook). */
    public Map<String, Object> configuracion() {
        Map<String, Object> c = new LinkedHashMap<>();
        c.put("google", googleClientId.isEmpty() ? null : googleClientId);
        c.put("facebook", facebookAppId.isEmpty() || facebookAppSecret.isEmpty() ? null : facebookAppId);
        return c;
    }

    public AuthResponse conGoogle(String idToken) {
        if (googleClientId.isEmpty()) throw new InvalidCredentialsException("El inicio con Google no está activo");
        Map<?, ?> info = pedir(UriComponentsBuilder.fromUriString("https://oauth2.googleapis.com/tokeninfo")
                .queryParam("id_token", idToken).build().toUri().toString(), "Google");
        boolean valido = googleClientId.equals(texto(info.get("aud")))
                && EMISORES_GOOGLE.contains(texto(info.get("iss")))
                && "true".equalsIgnoreCase(texto(info.get("email_verified")))
                && largo(info.get("exp")) * 1000 > System.currentTimeMillis();
        if (!valido) throw new InvalidCredentialsException("No pudimos verificar tu cuenta de Google");
        return entrar(texto(info.get("email")), texto(info.get("name")), texto(info.get("picture")));
    }

    public AuthResponse conFacebook(String accessToken) {
        if (configuracion().get("facebook") == null) throw new InvalidCredentialsException("El inicio con Facebook no está activo");
        Map<?, ?> depurar = pedir(UriComponentsBuilder.fromUriString("https://graph.facebook.com/debug_token")
                .queryParam("input_token", accessToken)
                .queryParam("access_token", facebookAppId + "|" + facebookAppSecret)
                .build().toUri().toString(), "Facebook");
        Object d = depurar.get("data");
        if (!(d instanceof Map<?, ?> datos) || !Boolean.TRUE.equals(datos.get("is_valid")) || !facebookAppId.equals(texto(datos.get("app_id")))) {
            throw new InvalidCredentialsException("No pudimos verificar tu cuenta de Facebook");
        }
        Map<?, ?> yo = pedir(UriComponentsBuilder.fromUriString("https://graph.facebook.com/me")
                .queryParam("fields", "name,email,picture.type(large)")
                .queryParam("access_token", accessToken)
                .build().toUri().toString(), "Facebook");
        String correo = texto(yo.get("email"));
        if (correo.isEmpty()) throw new InvalidCredentialsException("Tu Facebook no comparte un correo. Entra con tu correo y contraseña.");
        String foto = "";
        if (yo.get("picture") instanceof Map<?, ?> p && p.get("data") instanceof Map<?, ?> pd) foto = texto(pd.get("url"));
        return entrar(correo, texto(yo.get("name")), foto);
    }

    private AuthResponse entrar(String correoCrudo, String nombre, String foto) {
        String correo = correoCrudo.trim().toLowerCase(Locale.ROOT);
        if (correo.isEmpty()) throw new InvalidCredentialsException("El proveedor no entregó un correo");
        AppUser user = usuarios.findByCorreo(correo).orElseGet(() -> crearCliente(correo, nombre, foto));
        if ("INACTIVO".equalsIgnoreCase(user.getEstado())) {
            throw new InvalidCredentialsException("El usuario está inactivo. Contacte al administrador");
        }
        if (Boolean.FALSE.equals(user.getCorreoVerificado())) {
            // el proveedor ya confirmó que el correo es suyo
            user.setCorreoVerificado(true);
            usuarios.save(user);
        }
        String rol = usuarioRoles.findByUser_Id(user.getId()).stream().findFirst()
                .map(ur -> ur.getRole().getNombre()).orElse(CLIENTE);
        if (!CLIENTE.equals(rol)) {
            throw new InvalidCredentialsException("Las cuentas del equipo entran con correo y contraseña");
        }
        if ((user.getFotoPerfil() == null || user.getFotoPerfil().isBlank()) && !foto.isEmpty() && foto.length() <= 255) {
            user.setFotoPerfil(foto);
            usuarios.save(user);
        }
        return new AuthResponse(jwtService.generateToken(user, rol), user.getId(), user.getNombre(), user.getCorreo(), rol);
    }

    private AppUser crearCliente(String correo, String nombre, String foto) {
        AppUser u = new AppUser();
        u.setCorreo(correo);
        u.setNombre(nombre.isBlank() ? correo.substring(0, correo.indexOf('@')) : nombre.trim());
        // contraseña aleatoria que nadie conoce: la cuenta entra con el proveedor
        byte[] b = new byte[32];
        azar.nextBytes(b);
        u.setPasswordHash(encoder.encode(Base64.getEncoder().encodeToString(b)));
        u.setClaveLocal(false);
        u.setFotoPerfil(foto.length() <= 255 ? foto : null);
        u.setFechaRegistro(LocalDateTime.now());
        u.setEstado("ACTIVO");
        AppUser guardado = usuarios.save(u);
        Role cliente = roles.findByNombre(CLIENTE).orElseGet(() -> {
            Role r = new Role();
            r.setNombre(CLIENTE);
            r.setDescripcion("Usuario cliente de la plataforma");
            r.setEstado("ACTIVO");
            return roles.save(r);
        });
        UserRole ur = new UserRole();
        ur.setUser(guardado);
        ur.setRole(cliente);
        ur.setFechaAsignacion(LocalDateTime.now());
        ur.setEstado("ACTIVO");
        usuarioRoles.save(ur);
        return guardado;
    }

    private Map<?, ?> pedir(String url, String proveedor) {
        try {
            Map<?, ?> r = http.get().uri(java.net.URI.create(url)).retrieve().body(Map.class);
            if (r == null) throw new InvalidCredentialsException("No pudimos verificar tu cuenta de " + proveedor);
            return r;
        } catch (RestClientException e) {
            throw new InvalidCredentialsException("No pudimos verificar tu cuenta de " + proveedor, e);
        }
    }

    private static String texto(Object o) {
        return o == null ? "" : String.valueOf(o);
    }

    private static long largo(Object o) {
        try {
            return Long.parseLong(texto(o));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
