import { useMemo, useState } from "react";
import { useSesion } from "../../contexto/SesionContext";
import { cambiar, crear, leer, mensajeDeError, nombreRol, ROLES } from "../api";
import { Cargando, Chip, Confirmar, Lateral, Msj, Vacio, fecha, useAvisos, useDatos } from "../ui/ui";

const ROLES_PERSONAL = ROLES.filter(([v]) => v !== "CLIENTE");

function NuevoEmpleado({ alCerrar, alCrear }) {
  const [f, setF] = useState({ nombre: "", correo: "", password: "", rol: "PRODUCCION" });
  const [error, setError] = useState("");
  const [enviando, setEnviando] = useState(false);
  const guardar = async () => {
    setError("");
    if (f.nombre.trim().length < 2) return setError("Escribe el nombre.");
    if (!/^[^\s@]{1,64}@[^\s@.]{1,63}(\.[^\s@.]{1,63})+$/.test(f.correo.trim())) return setError("Revisa el correo.");
    if (f.password.length < 8) return setError("La contraseña debe tener al menos 8 caracteres.");
    setEnviando(true);
    try { alCrear(await crear("/api/auth/users", { ...f, nombre: f.nombre.trim(), correo: f.correo.trim().toLowerCase() })); }
    catch (e) { setError(mensajeDeError(e)); } finally { setEnviando(false); }
  };
  return (
    <Lateral titulo="Nuevo empleado" alCerrar={alCerrar} pie={<><button className="b" onClick={alCerrar}>Cancelar</button><button className="b azul" onClick={guardar} disabled={enviando} aria-busy={enviando}>{enviando ? "Creando…" : "Crear cuenta"}</button></>}>
      <label className="campo"><span>Nombre</span><input value={f.nombre} maxLength="100" onChange={(e) => setF({ ...f, nombre: e.target.value })} /></label>
      <label className="campo"><span>Correo</span><input type="email" value={f.correo} maxLength="120" onChange={(e) => setF({ ...f, correo: e.target.value })} autoComplete="off" /></label>
      <label className="campo"><span>Contraseña inicial</span><input type="password" value={f.password} maxLength="72" onChange={(e) => setF({ ...f, password: e.target.value })} autoComplete="new-password" /></label>
      <label className="campo"><span>Rol</span>
        <select value={f.rol} onChange={(e) => setF({ ...f, rol: e.target.value })}>{ROLES_PERSONAL.map(([v, t]) => <option key={v} value={v}>{t}</option>)}</select>
      </label>
      <p className="nota">Entrégale la contraseña en persona y pídele que la cambie. Producción diseña y fabrica, Calidad revisa, Tienda física maneja pedidos e inventario.</p>
      {error && <Msj tipo="mal">{error}</Msj>}
    </Lateral>
  );
}

/** Cuentas del personal y de los clientes. */
export default function Usuarios() {
  const { usuario } = useSesion();
  const avisar = useAvisos();
  const [vista, setVista] = useState("personal");
  const [nuevo, setNuevo] = useState(false);
  const [confirmar, setConfirmar] = useState(null);
  const [busqueda, setBusqueda] = useState("");
  const { datos, cargando, error, setDatos } = useDatos(() => leer("/api/auth/users"));
  const reemplazarFila = (u) => setDatos((l) => l.map((x) => (x.id === u.id ? u : x)));
  const lista = useMemo(() => (datos || [])
    .filter((u) => (vista === "personal" ? u.rol !== "CLIENTE" : u.rol === "CLIENTE"))
    .filter((u) => !busqueda || `${u.nombre} ${u.correo}`.toLowerCase().includes(busqueda.toLowerCase()))
    .sort((a, b) => a.nombre.localeCompare(b.nombre)), [datos, vista, busqueda]);

  const cambiarRol = async (u, rol) => {
    try { reemplazarFila(await cambiar(`/api/auth/users/${u.id}/role`, { rol })); avisar(`${u.nombre} ahora es ${nombreRol(rol)}`, "ok"); }
    catch (e) { avisar(mensajeDeError(e), "mal"); }
  };
  const cambiarEstado = async (u) => {
    const estado = u.estado === "ACTIVO" ? "INACTIVO" : "ACTIVO";
    try { reemplazarFila(await cambiar(`/api/auth/users/${u.id}/status`, { estado })); avisar(estado === "ACTIVO" ? `${u.nombre} puede volver a entrar` : `${u.nombre} ya no puede entrar`, "ok"); }
    catch (e) { avisar(mensajeDeError(e), "mal"); }
    setConfirmar(null);
  };
  const cuenta = (p) => (datos || []).filter((u) => (p ? u.rol !== "CLIENTE" : u.rol === "CLIENTE")).length;

  return (
    <>
      <div className="pag-cab">
        <div><h1>Usuarios</h1><p>Crea cuentas para tu equipo y decide qué puede hacer cada persona.</p></div>
        <div className="acc"><button className="b oro" onClick={() => setNuevo(true)}>Nuevo empleado</button></div>
      </div>
      <div className="filtros">
        <div className="seg" role="group" aria-label="Tipo de cuenta">
          <button aria-pressed={vista === "personal"} onClick={() => setVista("personal")}>Personal<span className="n">{cuenta(true)}</span></button>
          <button aria-pressed={vista === "clientes"} onClick={() => setVista("clientes")}>Clientes<span className="n">{cuenta(false)}</span></button>
        </div>
        <input className="in" type="search" placeholder="Buscar por nombre o correo…" value={busqueda} onChange={(e) => setBusqueda(e.target.value)} aria-label="Buscar usuario" />
      </div>
      {error && <Msj tipo="mal">{error}</Msj>}
      {cargando && !datos && <Cargando />}
      {datos && !lista.length && <Vacio titulo="Sin cuentas aquí">{vista === "personal" ? "Crea la primera con “Nuevo empleado”." : "Los clientes aparecen cuando se registran en la tienda."}</Vacio>}
      {lista.length > 0 && (
        <div className="tabla-caja">
          <table className="tabla">
            <thead><tr><th>Nombre</th><th>Correo</th><th>Rol</th><th>Estado</th><th>Desde</th><th></th></tr></thead>
            <tbody>
              {lista.map((u) => {
                const yo = u.id === usuario.id;
                return (
                  <tr key={u.id}>
                    <td><b>{u.nombre}</b>{yo && <small className="nota"> (tú)</small>}</td>
                    <td>{u.correo}</td>
                    <td>
                      {vista === "personal" && !yo
                        ? <select className="in" style={{ width: "auto" }} value={u.rol} onChange={(e) => cambiarRol(u, e.target.value)} aria-label={`Rol de ${u.nombre}`}>{ROLES_PERSONAL.map(([v, t]) => <option key={v} value={v}>{t}</option>)}</select>
                        : nombreRol(u.rol)}
                    </td>
                    <td><Chip estado={u.estado} texto={u.estado === "ACTIVO" ? "Activo" : undefined} /></td>
                    <td>{fecha(u.fechaRegistro)}</td>
                    <td>{!yo && <button className={"b chico " + (u.estado === "ACTIVO" ? "peligro" : "ok")} onClick={() => (u.estado === "ACTIVO" ? setConfirmar(u) : cambiarEstado(u))}>{u.estado === "ACTIVO" ? "Desactivar" : "Activar"}</button>}</td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
      {nuevo && <NuevoEmpleado alCerrar={() => setNuevo(false)} alCrear={(u) => { setDatos((l) => [...(l || []), u]); setNuevo(false); setVista("personal"); avisar(`Cuenta de ${u.nombre} creada`, "ok"); }} />}
      {confirmar && <Confirmar titulo={`Desactivar a ${confirmar.nombre}`} texto="No podrá entrar hasta que la actives de nuevo. Su historial se conserva." etiqueta="Desactivar" peligro alCerrar={() => setConfirmar(null)} alAceptar={() => cambiarEstado(confirmar)} />}
    </>
  );
}
