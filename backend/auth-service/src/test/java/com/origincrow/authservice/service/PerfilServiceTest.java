package com.origincrow.authservice.service;

import com.origincrow.authservice.client.VentasClient;
import com.origincrow.authservice.dto.DireccionRequest;
import com.origincrow.authservice.dto.EliminarCuentaRequest;
import com.origincrow.authservice.dto.PerfilRequest;
import com.origincrow.authservice.dto.PerfilResponse;
import com.origincrow.authservice.entity.AppUser;
import com.origincrow.authservice.entity.Direccion;
import com.origincrow.authservice.exception.BusinessException;
import com.origincrow.authservice.exception.ResourceNotFoundException;
import com.origincrow.authservice.exception.ServicioNoDisponibleException;
import com.origincrow.authservice.exception.TooManyAttemptsException;
import com.origincrow.authservice.repository.AppUserRepository;
import com.origincrow.authservice.repository.DireccionRepository;
import com.origincrow.authservice.repository.EmailVerificationTokenRepository;
import com.origincrow.authservice.repository.PasswordResetTokenRepository;
import com.origincrow.authservice.repository.SecurityEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PerfilServiceTest {

    private AppUserRepository usuarios;
    private DireccionRepository direcciones;
    private VentasClient ventas;
    private PasswordResetTokenRepository tokensClave;
    private EmailVerificationTokenRepository tokensCorreo;
    private SecurityEventRepository eventos;
    private PerfilService servicio;
    private AppUser ana;
    private final List<Direccion> guardadas = new ArrayList<>();

    @BeforeEach
    void preparar() {
        usuarios = mock(AppUserRepository.class);
        direcciones = mock(DireccionRepository.class);
        ventas = mock(VentasClient.class);
        tokensClave = mock(PasswordResetTokenRepository.class);
        tokensCorreo = mock(EmailVerificationTokenRepository.class);
        eventos = mock(SecurityEventRepository.class);
        SeguridadService seguridad = new SeguridadService(eventos, usuarios);
        servicio = new PerfilService(usuarios, direcciones, eventos, tokensClave, tokensCorreo, seguridad, ventas);

        ana = new AppUser();
        ana.setId(7L);
        ana.setNombre("Ana Pérez");
        ana.setCorreo("ana@correo.com");
        ana.setEstado("ACTIVO");
        ana.setPasswordHash(new BCryptPasswordEncoder().encode("clave-de-ana"));
        ana.setTelefono("3001234567");
        ana.setNumeroDocumento("1020304050");
        ana.setTipoDocumento("CC");
        when(usuarios.findByCorreo("ana@correo.com")).thenReturn(Optional.of(ana));
        when(usuarios.save(any())).thenAnswer(i -> i.getArgument(0));

        guardadas.clear();
        when(direcciones.save(any())).thenAnswer(i -> {
            Direccion d = i.getArgument(0);
            if (d.getId() == null) {
                d.setId((long) guardadas.size() + 1);
                guardadas.add(d);
            }
            return d;
        });
        when(direcciones.findByUser_IdOrderByPredeterminadaDescCreadaAsc(7L)).thenAnswer(i -> new ArrayList<>(guardadas));
        when(direcciones.countByUser_Id(7L)).thenAnswer(i -> (long) guardadas.size());
        when(direcciones.findByIdAndUser_Id(anyLong(), eq(7L))).thenAnswer(i ->
                guardadas.stream().filter(d -> d.getId().equals(i.getArgument(0))).findFirst());
    }

    private static DireccionRequest direccion(String alias, boolean principal) {
        DireccionRequest r = new DireccionRequest();
        r.setAlias(alias);
        r.setDestinatario("Ana Pérez");
        r.setTelefono("3001234567");
        r.setDepartamento("Antioquia");
        r.setCiudad("Medellín");
        r.setDireccion("Calle 10 # 20-30");
        r.setPredeterminada(principal);
        return r;
    }

    private static EliminarCuentaRequest eliminar(String confirmacion, String palabra) {
        EliminarCuentaRequest r = new EliminarCuentaRequest();
        r.setConfirmacion(confirmacion);
        r.setPalabra(palabra);
        return r;
    }

    // ------------------------------------------------------------ datos

    @Test
    @DisplayName("La descarga de datos trae solo los últimos 50 eventos de actividad")
    void descargaLimitaActividad() {
        when(eventos.findByCorreoOrderByFechaDesc(eq("ana@correo.com"), any())).thenReturn(List.of());
        servicio.exportar("ana@correo.com", "CLIENTE");
        verify(eventos).findByCorreoOrderByFechaDesc(eq("ana@correo.com"),
                argThat(p -> p.getPageNumber() == 0 && p.getPageSize() == PerfilService.ACTIVIDAD_EN_DESCARGA));
        assertEquals(50, PerfilService.ACTIVIDAD_EN_DESCARGA);
    }

    @Test
    @DisplayName("Actualiza nombre, celular, tallas y novedades; los vacíos quedan sin dato")
    void actualizaDatos() {
        PerfilRequest r = new PerfilRequest();
        r.setNombre("  Ana   María Pérez ");
        r.setTelefono("");
        r.setFechaNacimiento(LocalDate.of(2000, 5, 1));
        r.setTallaSuperior("M");
        r.setTallaGorra("S/M");
        r.setAjusteGorra("AJUSTABLE");
        r.setNovedadesCorreo(true);
        PerfilResponse p = servicio.actualizar("ana@correo.com", "CLIENTE", r);
        assertEquals("Ana María Pérez", p.nombre());
        assertNull(p.telefono());
        assertNull(p.numeroDocumento());
        assertEquals("M", p.tallaSuperior());
        assertEquals("S/M", p.tallaGorra());
        assertEquals("AJUSTABLE", p.ajusteGorra());
        assertTrue(p.novedadesCorreo());
        assertFalse(p.novedadesWhatsapp());
        assertEquals("ana@correo.com", p.correo());
    }

    @Test
    @DisplayName("El documento exige tipo y número juntos")
    void documentoCompleto() {
        PerfilRequest r = new PerfilRequest();
        r.setNombre("Ana");
        r.setTipoDocumento("CC");
        assertThrows(BusinessException.class, () -> servicio.actualizar("ana@correo.com", "CLIENTE", r));
    }

    // ------------------------------------------------------------ direcciones

    @Test
    @DisplayName("La primera dirección queda como principal y marcar otra quita la anterior")
    void direccionPrincipal() {
        var casa = servicio.crearDireccion("ana@correo.com", direccion("Casa", false));
        assertTrue(casa.predeterminada());
        var oficina = servicio.crearDireccion("ana@correo.com", direccion("Oficina", true));
        assertTrue(oficina.predeterminada());
        assertFalse(guardadas.get(0).isPredeterminada());
        servicio.predeterminar("ana@correo.com", casa.id());
        assertTrue(guardadas.get(0).isPredeterminada());
        assertFalse(guardadas.get(1).isPredeterminada());
    }

    @Test
    @DisplayName("Máximo 5 direcciones")
    void maximoDirecciones() {
        for (int i = 0; i < PerfilService.MAX_DIRECCIONES; i++) servicio.crearDireccion("ana@correo.com", direccion("D" + i, false));
        BusinessException e = assertThrows(BusinessException.class, () -> servicio.crearDireccion("ana@correo.com", direccion("Otra", false)));
        assertTrue(e.getMessage().contains("hasta 5"));
    }

    @Test
    @DisplayName("No se puede tocar la dirección de otra persona")
    void direccionAjena() {
        assertThrows(ResourceNotFoundException.class, () -> servicio.borrarDireccion("ana@correo.com", 99L));
        assertThrows(ResourceNotFoundException.class, () -> servicio.editarDireccion("ana@correo.com", 99L, direccion("X", false)));
    }

    @Test
    @DisplayName("Al borrar la principal, la siguiente pasa a ser principal")
    void borrarPrincipal() {
        var casa = servicio.crearDireccion("ana@correo.com", direccion("Casa", false));
        servicio.crearDireccion("ana@correo.com", direccion("Oficina", false));
        doAnswer(i -> { guardadas.remove((Direccion) i.getArgument(0)); return null; }).when(direcciones).delete(any());
        servicio.borrarDireccion("ana@correo.com", casa.id());
        assertEquals(1, guardadas.size());
        assertTrue(guardadas.get(0).isPredeterminada());
    }

    // ------------------------------------------------------------ eliminar

    @Test
    @DisplayName("Eliminar: borra datos personales, cambia el correo, cierra sesiones y avisa a ventas primero")
    void eliminaCuenta() {
        String quedo = servicio.eliminar("ana@correo.com", "CLIENTE", eliminar("clave-de-ana", "eliminar"));
        assertEquals("eliminada-7@cuentas.origincrow.invalid", quedo);
        assertEquals("Cuenta eliminada", ana.getNombre());
        assertNull(ana.getTelefono());
        assertNull(ana.getNumeroDocumento());
        assertEquals("INACTIVO", ana.getEstado());
        assertNotNull(ana.getEliminada());
        assertNotNull(ana.getSesionesDesde());
        assertFalse(new BCryptPasswordEncoder().matches("clave-de-ana", ana.getPasswordHash()));
        InOrder orden = inOrder(ventas, direcciones, usuarios);
        orden.verify(ventas).anonimizarCliente(7L);
        orden.verify(direcciones).deleteByUser_Id(7L);
        orden.verify(usuarios).save(ana);
        verify(tokensClave).deleteByUser_Id(7L);
        verify(tokensCorreo).deleteByUser_Id(7L);
    }

    @Test
    @DisplayName("Eliminar: contraseña equivocada o sin escribir ELIMINAR no borra nada")
    void eliminarMalConfirmado() {
        assertThrows(BusinessException.class, () -> servicio.eliminar("ana@correo.com", "CLIENTE", eliminar("otra", "ELIMINAR")));
        assertThrows(BusinessException.class, () -> servicio.eliminar("ana@correo.com", "CLIENTE", eliminar("clave-de-ana", "borrar")));
        verifyNoInteractions(ventas);
        assertEquals("ana@correo.com", ana.getCorreo());
    }

    @Test
    @DisplayName("Eliminar: 5 intentos fallidos bloquean (no sirve para adivinar la contraseña)")
    void eliminarBloqueaIntentos() {
        for (int i = 0; i < 5; i++) {
            assertThrows(BusinessException.class, () -> servicio.eliminar("ana@correo.com", "CLIENTE", eliminar("mal", "ELIMINAR")));
        }
        assertThrows(TooManyAttemptsException.class, () -> servicio.eliminar("ana@correo.com", "CLIENTE", eliminar("clave-de-ana", "ELIMINAR")));
        verifyNoInteractions(ventas);
    }

    @Test
    @DisplayName("Eliminar: cuenta creada con Google se confirma escribiendo el correo")
    void eliminarCuentaSocial() {
        ana.setClaveLocal(false);
        assertThrows(BusinessException.class, () -> servicio.eliminar("ana@correo.com", "CLIENTE", eliminar("clave-de-ana", "ELIMINAR")));
        servicio.eliminar("ana@correo.com", "CLIENTE", eliminar(" Ana@Correo.com ", "ELIMINAR"));
        assertEquals("Cuenta eliminada", ana.getNombre());
    }

    @Test
    @DisplayName("Eliminar: si ventas no responde o hay pedidos en camino, la cuenta no se toca")
    void eliminarSinVentas() {
        when(ventas.anonimizarCliente(7L)).thenThrow(new ServicioNoDisponibleException("no"));
        assertThrows(ServicioNoDisponibleException.class, () -> servicio.eliminar("ana@correo.com", "CLIENTE", eliminar("clave-de-ana", "ELIMINAR")));
        assertEquals("ana@correo.com", ana.getCorreo());
        verify(direcciones, never()).deleteByUser_Id(anyLong());
        verify(usuarios, never()).save(any());
    }

    @Test
    @DisplayName("Eliminar: las cuentas del equipo no se borran desde el perfil")
    void equipoNoSeElimina() {
        assertThrows(BusinessException.class, () -> servicio.eliminar("ana@correo.com", "ADMINISTRADOR", eliminar("clave-de-ana", "ELIMINAR")));
        verifyNoInteractions(ventas);
    }

    @Test
    @DisplayName("Una cuenta eliminada ya no tiene perfil")
    void eliminadaSinPerfil() {
        ana.setEliminada(LocalDateTime.now());
        assertThrows(RuntimeException.class, () -> servicio.perfil("ana@correo.com", "CLIENTE"));
    }

    @Test
    @DisplayName("La IP de la actividad se muestra a medias")
    void ipOculta() {
        assertEquals("181.52.*.*", PerfilService.ocultarIp("181.52.10.7"));
        assertEquals("2800:e2:*", PerfilService.ocultarIp("2800:e2:1:2::5"));
        assertNull(PerfilService.ocultarIp(null));
    }
}
