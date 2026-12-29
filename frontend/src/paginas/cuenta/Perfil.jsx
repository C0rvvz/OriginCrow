/* Secciones del perfil del cliente: mis datos, direcciones, sesiones y privacidad (descargar y eliminar). */
import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { Mensaje } from "../../componentes/Marco";
import CampoClave from "../../componentes/CampoClave";
import apiClient, { mensajeDeError } from "../../api/apiClient";
import { cerrarSesionLocal, guardarSesion } from "../../lib/sesion";
import { fechaCorta, fechaHora } from "../../lib/formato";
import { DEPARTAMENTOS, TALLAS_INFERIOR, TALLAS_SUPERIOR, TIPOS_DOCUMENTO } from "../../lib/colombia";

const TELEFONO = /^\+?[0-9 ]{7,15}$/;
export const AVISO_ELIMINADA = "oc-cuenta-eliminada";

function Campo({ id, etiqueta, error, ayuda, children }) {
  return (
    <div className={"campo" + (error ? " con-error" : "")}>
      <label htmlFor={id}>{etiqueta}</label>
      {children}
      <small id={"e-" + id}>{error || ayuda}</small>
    </div>
  );
}

const Cargando = () => <div className="cargando-lista" aria-busy="true"><i /><i /></div>;

/** Carga el perfil una vez y lo comparte entre secciones. */
export function usePerfil() {
  const [perfil, setPerfil] = useState(null);
  const [error, setError] = useState("");
  useEffect(() => {
    apiClient.get("/api/auth/perfil").then((r) => setPerfil(r.data)).catch((e) => setError(mensajeDeError(e, "No pudimos cargar tu perfil.")));
  }, []);
  return { perfil, setPerfil, error };
}

// ------------------------------------------------------------------ mis datos

export function MisDatos({ perfil, alGuardar }) {
  const inicial = (p) => ({
    nombre: p.nombre || "", telefono: p.telefono || "", fechaNacimiento: p.fechaNacimiento || "",
    tipoDocumento: p.tipoDocumento || "", numeroDocumento: p.numeroDocumento || "",
    tallaSuperior: p.tallaSuperior || "", tallaInferior: p.tallaInferior || "",
    novedadesCorreo: !!p.novedadesCorreo, novedadesWhatsapp: !!p.novedadesWhatsapp,
  });
  const [d, setD] = useState(() => inicial(perfil));
  const [err, setErr] = useState({});
  const [msj, setMsj] = useState(null);
  const [enviando, setEnviando] = useState(false);
  const hoy = new Date().toISOString().slice(0, 10);

  const cambiar = (k) => (e) => {
    const v = e.target.type === "checkbox" ? e.target.checked : e.target.value;
    setD((x) => ({ ...x, [k]: v }));
    setErr((x) => ({ ...x, [k]: undefined }));
    setMsj(null);
  };

  const enviar = async (e) => {
    e.preventDefault();
    const x = {};
    if (d.nombre.trim().length < 2) x.nombre = "Escribe tu nombre.";
    if (d.telefono.trim() && !TELEFONO.test(d.telefono.trim())) x.telefono = "Escribe un celular válido, por ejemplo 300 123 4567.";
    if (d.fechaNacimiento && d.fechaNacimiento >= hoy) x.fechaNacimiento = "La fecha debe ser anterior a hoy.";
    if (d.tipoDocumento && !d.numeroDocumento.trim()) x.numeroDocumento = "Escribe el número de documento.";
    if (!d.tipoDocumento && d.numeroDocumento.trim()) x.tipoDocumento = "Elige el tipo de documento.";
    if (d.numeroDocumento.trim() && !/^[0-9A-Za-z-]{4,20}$/.test(d.numeroDocumento.trim())) x.numeroDocumento = "Solo números o letras, entre 4 y 20.";
    setErr(x);
    if (Object.keys(x).length) return;
    setEnviando(true);
    try {
      const r = await apiClient.put("/api/auth/perfil", { ...d, fechaNacimiento: d.fechaNacimiento || null });
      setD(inicial(r.data));
      alGuardar(r.data);
      setMsj({ tipo: "ok", t: "Guardamos tus datos." });
    } catch (er) {
      setMsj({ tipo: "mal", t: mensajeDeError(er, "No pudimos guardar tus datos.") });
    } finally {
      setEnviando(false);
    }
  };

  return (
    <form className="tarjeta-form perfil-form" onSubmit={enviar} noValidate>
      <h2>Mis datos</h2>
      <p className="ayuda-form">Con estos datos llenamos más rápido tus pedidos. Solo tú y el equipo que despacha los ven.</p>
      <div className="perfil-rejilla">
        <Campo id="p-nombre" etiqueta="Nombre completo" error={err.nombre}>
          <input id="p-nombre" autoComplete="name" value={d.nombre} onChange={cambiar("nombre")} maxLength={80} aria-invalid={!!err.nombre} aria-describedby="e-p-nombre" />
        </Campo>
        <Campo id="p-correo" etiqueta="Correo" ayuda="Para cambiarlo escríbenos: lo confirmamos antes por seguridad.">
          <input id="p-correo" value={perfil.correo} readOnly aria-describedby="e-p-correo" />
        </Campo>
        <Campo id="p-tel" etiqueta="Celular" error={err.telefono} ayuda="Opcional. Para avisarte del envío.">
          <input id="p-tel" type="tel" autoComplete="tel" inputMode="tel" value={d.telefono} onChange={cambiar("telefono")} maxLength={18} aria-invalid={!!err.telefono} aria-describedby="e-p-tel" />
        </Campo>
        <Campo id="p-nac" etiqueta="Fecha de nacimiento" error={err.fechaNacimiento} ayuda="Opcional.">
          <input id="p-nac" type="date" autoComplete="bday" max={hoy} value={d.fechaNacimiento} onChange={cambiar("fechaNacimiento")} aria-invalid={!!err.fechaNacimiento} aria-describedby="e-p-nac" />
        </Campo>
        <Campo id="p-tipo" etiqueta="Tipo de documento" error={err.tipoDocumento} ayuda="Opcional, para la factura.">
          <select id="p-tipo" value={d.tipoDocumento} onChange={cambiar("tipoDocumento")} aria-describedby="e-p-tipo">
            <option value="">Sin documento</option>
            {TIPOS_DOCUMENTO.map(([v, t]) => <option key={v} value={v}>{t}</option>)}
          </select>
        </Campo>
        <Campo id="p-doc" etiqueta="Número de documento" error={err.numeroDocumento}>
          <input id="p-doc" inputMode="numeric" value={d.numeroDocumento} onChange={cambiar("numeroDocumento")} maxLength={20} disabled={!d.tipoDocumento} aria-invalid={!!err.numeroDocumento} aria-describedby="e-p-doc" />
        </Campo>
      </div>

      <h3 className="perfil-sub">Mis tallas</h3>
      <p className="ayuda-form">Guárdalas para tenerlas a mano cuando compres.</p>
      <div className="perfil-rejilla">
        <Campo id="p-ts" etiqueta="Camisetas y buzos">
          <select id="p-ts" value={d.tallaSuperior} onChange={cambiar("tallaSuperior")}>
            <option value="">Sin elegir</option>
            {TALLAS_SUPERIOR.map((t) => <option key={t}>{t}</option>)}
          </select>
        </Campo>
        <Campo id="p-ti" etiqueta="Pantalones">
          <select id="p-ti" value={d.tallaInferior} onChange={cambiar("tallaInferior")}>
            <option value="">Sin elegir</option>
            {TALLAS_INFERIOR.map((t) => <option key={t}>{t}</option>)}
          </select>
        </Campo>
      </div>

      <h3 className="perfil-sub">Novedades</h3>
      <div className="campo-check">
        <label><input type="checkbox" checked={d.novedadesCorreo} onChange={cambiar("novedadesCorreo")} /><span>Quiero recibir por correo los lanzamientos de nuevas ediciones.</span></label>
      </div>
      <div className="campo-check">
        <label><input type="checkbox" checked={d.novedadesWhatsapp} onChange={cambiar("novedadesWhatsapp")} /><span>Quiero recibir avisos por WhatsApp (necesitamos tu celular).</span></label>
      </div>
      <p className="ayuda-form">Puedes quitar la autorización cuando quieras. Los avisos de tus pedidos llegan igual.</p>

      {msj && <Mensaje tipo={msj.tipo}>{msj.t}</Mensaje>}
      <button className="btn negro" disabled={enviando}>{enviando ? "UN MOMENTO…" : "GUARDAR CAMBIOS"}</button>
      {perfil.fechaRegistro && <p className="perfil-desde">Parte de Origin Crow desde el {fechaCorta(perfil.fechaRegistro)}.</p>}
    </form>
  );
}

// ------------------------------------------------------------------ direcciones

const DIR_VACIA = { alias: "", destinatario: "", telefono: "", departamento: "Antioquia", ciudad: "", direccion: "", detalle: "", barrio: "", indicaciones: "", predeterminada: false };

function FormDireccion({ inicial, alGuardar, alCancelar }) {
  const [d, setD] = useState({ ...DIR_VACIA, ...inicial });
  const [err, setErr] = useState({});
  const [error, setError] = useState("");
  const [enviando, setEnviando] = useState(false);
  const cambiar = (k) => (e) => {
    const v = e.target.type === "checkbox" ? e.target.checked : e.target.value;
    setD((x) => ({ ...x, [k]: v }));
    setErr((x) => ({ ...x, [k]: undefined }));
  };
  const enviar = async (e) => {
    e.preventDefault();
    const x = {};
    if (!d.alias.trim()) x.alias = "Ponle un nombre, por ejemplo Casa.";
    if (d.destinatario.trim().length < 2) x.destinatario = "Escribe quién recibe.";
    if (!TELEFONO.test(d.telefono.trim())) x.telefono = "Escribe un celular válido.";
    if (d.ciudad.trim().length < 3) x.ciudad = "Escribe la ciudad o municipio.";
    if (d.direccion.trim().length < 5) x.direccion = "Escribe la dirección (calle, número).";
    setErr(x);
    if (Object.keys(x).length) return;
    setEnviando(true);
    setError("");
    try {
      const r = d.id ? await apiClient.put(`/api/auth/perfil/direcciones/${d.id}`, d) : await apiClient.post("/api/auth/perfil/direcciones", d);
      alGuardar(r.data);
    } catch (er) {
      setError(mensajeDeError(er, "No pudimos guardar la dirección."));
      setEnviando(false);
    }
  };
  const texto = (k, etiqueta, props = {}) => (
    <Campo id={"d-" + k} etiqueta={etiqueta} error={err[k]} ayuda={props.ayuda}>
      <input id={"d-" + k} value={d[k]} onChange={cambiar(k)} aria-invalid={!!err[k]} aria-describedby={"e-d-" + k} {...props.input} />
    </Campo>
  );
  return (
    <form className="tarjeta-form dir-form" onSubmit={enviar} noValidate>
      <h2>{d.id ? "Editar dirección" : "Nueva dirección"}</h2>
      <div className="perfil-rejilla">
        {texto("alias", "Nombre", { input: { maxLength: 40, placeholder: "Casa, Oficina…" } })}
        {texto("destinatario", "Quién recibe", { input: { autoComplete: "name", maxLength: 120 } })}
        {texto("telefono", "Celular", { input: { type: "tel", autoComplete: "tel", inputMode: "tel", maxLength: 18 } })}
        <Campo id="d-departamento" etiqueta="Departamento">
          <select id="d-departamento" value={d.departamento} onChange={cambiar("departamento")} autoComplete="address-level1">
            {DEPARTAMENTOS.map((t) => <option key={t}>{t}</option>)}
          </select>
        </Campo>
        {texto("ciudad", "Ciudad o municipio", { input: { autoComplete: "address-level2", maxLength: 80 } })}
        {texto("barrio", "Barrio", { ayuda: "Opcional.", input: { maxLength: 80 } })}
        {texto("direccion", "Dirección", { input: { autoComplete: "address-line1", maxLength: 160, placeholder: "Calle 10 # 20-30" } })}
        {texto("detalle", "Apartamento, torre o interior", { ayuda: "Opcional.", input: { autoComplete: "address-line2", maxLength: 80 } })}
      </div>
      <div className="campo">
        <label htmlFor="d-indicaciones">Indicaciones para el mensajero</label>
        <textarea id="d-indicaciones" rows={2} maxLength={200} value={d.indicaciones} onChange={cambiar("indicaciones")} placeholder="Opcional. Ej.: dejar en portería" />
        <small />
      </div>
      <div className="campo-check">
        <label><input type="checkbox" checked={d.predeterminada} onChange={cambiar("predeterminada")} /><span>Usar esta dirección por defecto en mis pedidos</span></label>
      </div>
      {error && <Mensaje tipo="mal">{error}</Mensaje>}
      <div className="fila-botones">
        <button className="btn negro" disabled={enviando}>{enviando ? "UN MOMENTO…" : "GUARDAR DIRECCIÓN"}</button>
        <button type="button" className="btn linea" onClick={alCancelar}>CANCELAR</button>
      </div>
    </form>
  );
}

export function Direcciones() {
  const [lista, setLista] = useState(null);
  const [error, setError] = useState("");
  const [editando, setEditando] = useState(null); // null | {} (nueva) | dirección
  const [aviso, setAviso] = useState("");
  const cargar = () => apiClient.get("/api/auth/perfil/direcciones").then((r) => setLista(r.data)).catch((e) => setError(mensajeDeError(e, "No pudimos cargar tus direcciones.")));
  useEffect(() => { cargar(); }, []);

  const principal = async (id) => {
    try { await apiClient.post(`/api/auth/perfil/direcciones/${id}/predeterminada`); cargar(); } catch (e) { setAviso(mensajeDeError(e, "No pudimos cambiarla.")); }
  };
  const borrar = async (dir) => {
    if (!window.confirm(`¿Borrar la dirección "${dir.alias}"?`)) return;
    try { await apiClient.delete(`/api/auth/perfil/direcciones/${dir.id}`); cargar(); } catch (e) { setAviso(mensajeDeError(e, "No pudimos borrarla.")); }
  };

  if (error) return <Mensaje tipo="mal">{error}</Mensaje>;
  if (!lista) return <Cargando />;
  if (editando) return <FormDireccion inicial={editando} alCancelar={() => setEditando(null)} alGuardar={() => { setEditando(null); cargar(); }} />;

  return (
    <div className="direcciones">
      {aviso && <Mensaje tipo="mal">{aviso}</Mensaje>}
      {!lista.length ? (
        <div className="vacio-cuenta">
          <img src="/img/cuervo-negro.webp" alt="" width="60" height="64" />
          <b>Sin direcciones guardadas</b>
          <p>Guarda tu casa o tu oficina y el pago se llena solo.</p>
          <button className="btn negro" onClick={() => setEditando({})}>AGREGAR DIRECCIÓN</button>
        </div>
      ) : (
        <>
          <ul className="lista-direcciones">
            {lista.map((d) => (
              <li key={d.id} className={d.predeterminada ? "principal" : ""}>
                <div className="dir-cab"><b>{d.alias}</b>{d.predeterminada && <span className="etiqueta-estado est-ok">Por defecto</span>}</div>
                <p>{d.destinatario} · {d.telefono}</p>
                <p>{[d.direccion, d.detalle].filter(Boolean).join(", ")}</p>
                <p>{[d.barrio, d.ciudad, d.departamento].filter(Boolean).join(", ")}</p>
                {d.indicaciones && <p className="dir-nota">{d.indicaciones}</p>}
                <div className="dir-acciones">
                  <button className="btn-texto" onClick={() => setEditando(d)}>Editar</button>
                  {!d.predeterminada && <button className="btn-texto" onClick={() => principal(d.id)}>Usar por defecto</button>}
                  <button className="btn-texto" onClick={() => borrar(d)}>Borrar</button>
                </div>
              </li>
            ))}
          </ul>
          {lista.length < 5
            ? <button className="btn linea" onClick={() => setEditando({})}>AGREGAR DIRECCIÓN</button>
            : <p className="ayuda-form">Tienes el máximo de 5 direcciones.</p>}
        </>
      )}
    </div>
  );
}

// ------------------------------------------------------------------ sesiones y actividad

const EVENTOS = {
  LOGIN: "Inicio de sesión",
  LOGIN_GOOGLE: "Inicio de sesión con Google",
  LOGIN_FACEBOOK: "Inicio de sesión con Facebook",
  LOGIN_FALLIDO: "Contraseña equivocada",
  BLOQUEO: "Cuenta bloqueada 15 min por intentos",
  LOGIN_BLOQUEADO: "Intento durante el bloqueo",
  REGISTRO: "Cuenta creada",
  CORREO_VERIFICADO: "Correo confirmado",
  CORREO_CAMBIADO: "Correo corregido",
  VERIFICACION_REENVIADA: "Correo de confirmación reenviado",
  RECUPERAR_PEDIDO: "Pidió recuperar la contraseña",
  CLAVE_RESTABLECIDA: "Contraseña restablecida",
  CLAVE_CAMBIADA: "Cambio de contraseña",
  PERFIL_ACTUALIZADO: "Datos actualizados",
  SESIONES_CERRADAS: "Se cerraron las sesiones",
  DATOS_DESCARGADOS: "Descarga de sus datos",
};

function navegador(ua) {
  if (!ua) return "";
  const n = /Edg\//.test(ua) ? "Edge" : /OPR\//.test(ua) ? "Opera" : /Chrome\//.test(ua) ? "Chrome" : /Firefox\//.test(ua) ? "Firefox" : /Safari\//.test(ua) ? "Safari" : "Navegador";
  const so = /iPhone|iPad/.test(ua) ? "iPhone" : /Android/.test(ua) ? "Android" : /Windows/.test(ua) ? "Windows" : /Mac OS/.test(ua) ? "Mac" : /Linux/.test(ua) ? "Linux" : "";
  return so ? `${n} en ${so}` : n;
}

export function Sesiones() {
  const [actividad, setActividad] = useState(null);
  const [msj, setMsj] = useState(null);
  const [enviando, setEnviando] = useState(false);
  useEffect(() => { apiClient.get("/api/auth/perfil/actividad").then((r) => setActividad(r.data)).catch(() => setActividad([])); }, []);

  const cerrarTodas = async () => {
    setEnviando(true);
    try {
      const r = await apiClient.post("/api/auth/perfil/sesiones/cerrar");
      guardarSesion(r.data);
      setMsj({ tipo: "ok", t: "Listo. Cerramos tu sesión en los demás dispositivos; en este sigues adentro." });
    } catch (e) {
      setMsj({ tipo: "mal", t: mensajeDeError(e, "No pudimos cerrar las sesiones.") });
    } finally {
      setEnviando(false);
    }
  };

  return (
    <div className="tarjeta-form sesiones">
      <h2>Sesiones</h2>
      <p className="ayuda-form">¿Entraste en un computador prestado o perdiste el celular? Cierra la sesión en todos lados.</p>
      {msj && <Mensaje tipo={msj.tipo}>{msj.t}</Mensaje>}
      <button className="btn linea" onClick={cerrarTodas} disabled={enviando}>{enviando ? "UN MOMENTO…" : "CERRAR SESIÓN EN LOS DEMÁS DISPOSITIVOS"}</button>
      <h3 className="perfil-sub">Actividad reciente</h3>
      {!actividad ? <Cargando /> : !actividad.length ? <p className="ayuda-form">Todavía no hay actividad para mostrar.</p> : (
        <ul className="lista-actividad">
          {actividad.map((a, i) => (
            <li key={i} className={/FALLIDO|BLOQUEO|BLOQUEADO/.test(a.tipo) ? "alerta" : ""}>
              <b>{EVENTOS[a.tipo] || a.tipo.replace(/_/g, " ").toLowerCase()}</b>
              <small>{fechaHora(a.fecha)}{a.navegador ? " · " + navegador(a.navegador) : ""}{a.ip ? " · IP " + a.ip : ""}</small>
            </li>
          ))}
        </ul>
      )}
      <p className="ayuda-form">¿Ves algo que no hiciste? Cambia tu contraseña aquí arriba y cierra las demás sesiones.</p>
    </div>
  );
}

// ------------------------------------------------------------------ privacidad

function descargar(nombre, datos) {
  const url = URL.createObjectURL(new Blob([JSON.stringify(datos, null, 2)], { type: "application/json" }));
  const a = document.createElement("a");
  a.href = url;
  a.download = nombre;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}

function DescargarDatos() {
  const [estado, setEstado] = useState(null);
  const bajar = async () => {
    setEstado({ tipo: "info", t: "Preparando tu archivo…" });
    try {
      const [perfil, pedidos, prendas, escaneos] = await Promise.all([
        apiClient.get("/api/auth/perfil/datos"),
        apiClient.get("/api/orders/my").catch(() => ({ data: [] })),
        apiClient.get("/api/my-garments").catch(() => ({ data: [] })),
        apiClient.get("/api/my-garments/scans").catch(() => ({ data: [] })),
      ]);
      descargar(`mis-datos-origin-crow-${new Date().toISOString().slice(0, 10)}.json`, {
        ...perfil.data, pedidos: pedidos.data, prendas: prendas.data, escaneos: escaneos.data,
      });
      setEstado({ tipo: "ok", t: "Listo, descargamos el archivo con tus datos." });
    } catch (e) {
      setEstado({ tipo: "mal", t: mensajeDeError(e, "No pudimos preparar el archivo.") });
    }
  };
  return (
    <div className="tarjeta-form">
      <h2>Descargar mis datos</h2>
      <p className="ayuda-form">Un archivo con tu perfil, direcciones, pedidos, prendas vinculadas, prendas escaneadas y la actividad de tu cuenta.</p>
      {estado && <Mensaje tipo={estado.tipo}>{estado.t}</Mensaje>}
      <button className="btn linea" onClick={bajar}>DESCARGAR ARCHIVO</button>
    </div>
  );
}

const MOTIVOS = ["", "Ya no voy a comprar", "Recibo demasiados correos", "Tengo otra cuenta", "Me preocupa mi privacidad", "Otro"];

function EliminarCuenta({ perfil }) {
  const [abierto, setAbierto] = useState(false);
  const [d, setD] = useState({ confirmacion: "", palabra: "", motivo: "" });
  const [err, setErr] = useState({});
  const [error, setError] = useState("");
  const [enviando, setEnviando] = useState(false);
  const conClave = perfil.claveLocal;
  const cambiar = (k) => (e) => { setD((x) => ({ ...x, [k]: e.target.value })); setErr((x) => ({ ...x, [k]: undefined })); setError(""); };

  const enviar = async (e) => {
    e.preventDefault();
    const x = {};
    if (!d.confirmacion.trim()) x.confirmacion = conClave ? "Escribe tu contraseña." : "Escribe tu correo.";
    if (d.palabra.trim().toUpperCase() !== "ELIMINAR") x.palabra = "Escribe ELIMINAR en mayúsculas.";
    setErr(x);
    if (Object.keys(x).length) return;
    setEnviando(true);
    try {
      await apiClient.post("/api/auth/perfil/eliminar", d);
      try { sessionStorage.setItem(AVISO_ELIMINADA, "1"); } catch { /* modo privado */ }
      cerrarSesionLocal();
    } catch (er) {
      setError(mensajeDeError(er, "No pudimos eliminar tu cuenta."));
      setEnviando(false);
    }
  };

  return (
    <div className="tarjeta-form eliminar-cuenta">
      <h2>Eliminar mi cuenta</h2>
      <p className="ayuda-form">Es tu derecho (Ley 1581 de 2012) y lo haces aquí mismo, sin escribirnos.</p>
      <ul className="lista-efectos">
        <li><b>Se borra:</b> tu nombre, correo, celular, documento, fecha de nacimiento, tallas, direcciones y preferencias. Tu sesión se cierra en todos lados.</li>
        <li><b>Se cancela:</b> cualquier pedido que no hayas pagado; esas prendas vuelven a la tienda.</li>
        <li><b>Se guarda sin tus datos:</b> el valor y las prendas de tus compras, porque la ley nos pide conservar las facturas. El registro de seguridad se borra solo a los 90 días.</li>
        <li><b>Tus prendas siguen siendo originales:</b> el QR sigue mostrando que la prenda es auténtica, sin datos tuyos.</li>
      </ul>
      {!abierto ? (
        <button className="btn linea peligro-linea" onClick={() => setAbierto(true)}>QUIERO ELIMINAR MI CUENTA</button>
      ) : (
        <form onSubmit={enviar} noValidate>
          <Campo id="el-motivo" etiqueta="¿Por qué te vas? (opcional)">
            <select id="el-motivo" value={d.motivo} onChange={cambiar("motivo")}>
              {MOTIVOS.map((m) => <option key={m} value={m}>{m || "Prefiero no decir"}</option>)}
            </select>
          </Campo>
          {conClave ? (
            <CampoClave id="el-clave" etiqueta="Tu contraseña" valor={d.confirmacion} alCambiar={cambiar("confirmacion")} autoComplete="current-password" error={err.confirmacion} />
          ) : (
            <Campo id="el-correo" etiqueta={`Escribe tu correo (${perfil.correo})`} error={err.confirmacion} ayuda="Entraste con Google o Facebook, por eso confirmamos con tu correo.">
              <input id="el-correo" type="email" autoComplete="off" value={d.confirmacion} onChange={cambiar("confirmacion")} aria-invalid={!!err.confirmacion} aria-describedby="e-el-correo" />
            </Campo>
          )}
          <Campo id="el-palabra" etiqueta="Escribe ELIMINAR para confirmar" error={err.palabra}>
            <input id="el-palabra" autoComplete="off" autoCapitalize="characters" value={d.palabra} onChange={cambiar("palabra")} aria-invalid={!!err.palabra} aria-describedby="e-el-palabra" />
          </Campo>
          {error && <Mensaje tipo="mal">{error}</Mensaje>}
          <div className="fila-botones">
            <button className="btn peligro" disabled={enviando}>{enviando ? "ELIMINANDO…" : "ELIMINAR MI CUENTA"}</button>
            <button type="button" className="btn linea" onClick={() => { setAbierto(false); setD({ confirmacion: "", palabra: "", motivo: "" }); setErr({}); setError(""); }}>MEJOR NO</button>
          </div>
        </form>
      )}
    </div>
  );
}

export function Privacidad({ perfil }) {
  return (
    <div className="privacidad-cuenta">
      <DescargarDatos />
      <EliminarCuenta perfil={perfil} />
      <p className="ayuda-form">Más sobre cómo cuidamos tus datos en la <Link to="/privacidad">política de privacidad</Link>.</p>
    </div>
  );
}
