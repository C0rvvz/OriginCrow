import { useMemo, useState } from "react";
import { crear, leer, mensajeDeError, nombreRol } from "../api";
import { Cargando, Confirmar, Msj, Vacio, fecha, useAvisos, useDatos } from "../ui/ui";

const TIPOS = {
  LOGIN: ["Entró", "ok"],
  LOGIN_GOOGLE: ["Entró con Google", "ok"],
  LOGIN_FACEBOOK: ["Entró con Facebook", "ok"],
  REGISTRO: ["Creó su cuenta", "info"],
  LOGIN_FALLIDO: ["Contraseña incorrecta", "aviso"],
  BLOQUEO: ["Bloqueada por intentos", "mal"],
  LOGIN_BLOQUEADO: ["Intento durante el bloqueo", "mal"],
  RECUPERAR_PEDIDO: ["Pidió recuperar contraseña", "info"],
  CLAVE_RESTABLECIDA: ["Recuperó su contraseña", "info"],
  CLAVE_CAMBIADA: ["Cambió su contraseña", "info"],
  SESIONES_CERRADAS: ["Sesiones cerradas", "aviso"],
};
const FILTROS = [["todo", "Todo"], ["alertas", "Alertas"], ["accesos", "Accesos"], ["claves", "Contraseñas"]];
const GRUPO = {
  alertas: ["LOGIN_FALLIDO", "BLOQUEO", "LOGIN_BLOQUEADO", "SESIONES_CERRADAS"],
  accesos: ["LOGIN", "LOGIN_GOOGLE", "LOGIN_FACEBOOK", "REGISTRO"],
  claves: ["RECUPERAR_PEDIDO", "CLAVE_RESTABLECIDA", "CLAVE_CAMBIADA"],
};

/** Navegador legible a partir del user-agent. */
function navegador(ua) {
  if (!ua) return "";
  const so = /iPhone|iPad/.test(ua) ? "iPhone" : /Android/.test(ua) ? "Android" : /Windows/.test(ua) ? "Windows" : /Mac OS/.test(ua) ? "Mac" : /Linux/.test(ua) ? "Linux" : "";
  const nav = /Edg\//.test(ua) ? "Edge" : /OPR\//.test(ua) ? "Opera" : /Chrome\//.test(ua) ? "Chrome" : /Firefox\//.test(ua) ? "Firefox" : /Safari\//.test(ua) ? "Safari" : "";
  return [nav, so].filter(Boolean).join(" · ") || ua.slice(0, 40);
}

/** Vista del administrador: quién entró, intentos fallidos, bloqueos y cierre de sesiones. */
export default function Seguridad() {
  const avisar = useAvisos();
  const [filtro, setFiltro] = useState("todo");
  const [cerrar, setCerrar] = useState(null);
  const eventos = useDatos(() => leer("/api/auth/security/events", { params: { limite: 300 } }));
  const usuarios = useDatos(() => leer("/api/auth/users"));
  const lista = useMemo(() => (eventos.datos || []).filter((e) => filtro === "todo" || GRUPO[filtro].includes(e.tipo)), [eventos.datos, filtro]);
  const hace24 = Date.now() - 864e5;
  const fallidos24 = (eventos.datos || []).filter((e) => GRUPO.alertas.includes(e.tipo) && new Date(e.fecha).getTime() > hace24).length;
  const bloqueos24 = (eventos.datos || []).filter((e) => e.tipo === "BLOQUEO" && new Date(e.fecha).getTime() > hace24).length;
  const equipo = (usuarios.datos || []).filter((u) => u.rol !== "CLIENTE");

  const cerrarSesiones = async (u) => {
    try { const r = await crear(`/api/auth/users/${u.id}/cerrar-sesiones`); avisar(r.mensaje, "ok"); eventos.recargar(); }
    catch (e) { avisar(mensajeDeError(e), "mal"); }
    setCerrar(null);
  };

  return (
    <>
      <div className="pag-cab">
        <div><h1>Seguridad</h1><p>Quién entró, los intentos fallidos y los bloqueos de los últimos 90 días.</p></div>
        <div className="acc"><button className="b" onClick={() => eventos.recargar()}>Actualizar</button></div>
      </div>
      <div className="kpis">
        <div className={"kpi" + (fallidos24 ? " alerta" : "")}><small>Alertas en 24 h</small><b>{fallidos24}</b></div>
        <div className={"kpi" + (bloqueos24 ? " alerta" : "")}><small>Cuentas bloqueadas en 24 h</small><b>{bloqueos24}</b></div>
        <div className="kpi"><small>Personas del equipo</small><b>{equipo.length}</b></div>
      </div>
      <Msj tipo="info" titulo="Cómo te protege la tienda">
        Cinco contraseñas incorrectas seguidas bloquean esa cuenta 15 minutos. Las cuentas del equipo tienen una sola sesión: entrar en otro equipo cierra la anterior, y el panel se cierra tras 2 minutos sin uso. Si alguien pierde su celular, cierra sus sesiones aquí.
      </Msj>

      <h2 className="sub">Sesiones del equipo</h2>
      {usuarios.cargando && !usuarios.datos && <Cargando filas={2} />}
      {equipo.length > 0 && (
        <div className="tabla-caja">
          <table className="tabla">
            <thead><tr><th>Nombre</th><th>Correo</th><th>Rol</th><th></th></tr></thead>
            <tbody>
              {equipo.map((u) => (
                <tr key={u.id}>
                  <td><b>{u.nombre}</b></td><td>{u.correo}</td><td>{nombreRol(u.rol)}</td>
                  <td><button className="b chico peligro" onClick={() => setCerrar(u)}>Cerrar sesiones</button></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <h2 className="sub">Actividad</h2>
      <div className="filtros">
        <div className="seg" role="group" aria-label="Filtrar actividad">
          {FILTROS.map(([v, t]) => <button key={v} aria-pressed={filtro === v} onClick={() => setFiltro(v)}>{t}</button>)}
        </div>
      </div>
      {eventos.error && <Msj tipo="mal">{eventos.error}</Msj>}
      {eventos.cargando && !eventos.datos && <Cargando />}
      {eventos.datos && !lista.length && <Vacio titulo="Sin actividad aquí">Cuando alguien entre o falle una contraseña, aparece en esta lista.</Vacio>}
      {lista.length > 0 && (
        <div className="tabla-caja">
          <table className="tabla">
            <thead><tr><th>Cuándo</th><th>Qué pasó</th><th>Cuenta</th><th>IP</th><th>Dispositivo</th></tr></thead>
            <tbody>
              {lista.map((e) => {
                const [texto, clase] = TIPOS[e.tipo] || [e.tipo, "info"];
                return (
                  <tr key={e.id}>
                    <td>{fecha(e.fecha)}</td>
                    <td><span className={"chip " + clase}>{texto}</span>{e.detalle && <small className="nota"> {e.detalle}</small>}</td>
                    <td>{e.correo}</td>
                    <td><code>{e.ip}</code></td>
                    <td>{navegador(e.navegador)}</td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
      {cerrar && <Confirmar titulo={`Cerrar las sesiones de ${cerrar.nombre}`} texto="Tendrá que volver a iniciar sesión en todos sus dispositivos." etiqueta="Cerrar sesiones" peligro alCerrar={() => setCerrar(null)} alAceptar={() => cerrarSesiones(cerrar)} />}
    </>
  );
}
