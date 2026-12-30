/* Secciones del perfil del cliente: mis datos, direcciones, sesiones y privacidad (descargar y eliminar). */
import { useCallback, useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { AvisoFlotante, Mensaje } from "../../componentes/Marco";
import { EVENTOS, navegador } from "../../lib/actividad";
import CampoClave from "../../componentes/CampoClave";
import apiClient, { mensajeDeError } from "../../api/apiClient";
import { cerrarSesionLocal, guardarSesion } from "../../lib/sesion";
import { fechaCorta, fechaHora } from "../../lib/formato";
import { AJUSTES_GORRA, DEPARTAMENTOS, TALLAS_GORRA, TALLAS_INFERIOR, TALLAS_SUPERIOR, TIPOS_DOCUMENTO } from "../../lib/colombia";
import SelectorCiudad from "../../componentes/SelectorCiudad";
import CampoDireccion from "../../componentes/CampoDireccion";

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

/** Fila de tallas como botones para tocar (uno a la vez); `pronto` la marca como próximamente. */
function ChipsTalla({ etiqueta, opciones, valor, alElegir, pronto }) {
  return (
    <div className="chips-talla">
      <p className="chips-et">{etiqueta}{pronto && <span className="pronto">PRÓXIMAMENTE</span>}</p>
      {pronto && <p className="chips-nota">{pronto}</p>}
      <div className="chips" role="group" aria-label={etiqueta}>
        {opciones.map(([v, t]) => (
          <button type="button" key={v} aria-pressed={valor === v} onClick={() => alElegir(v)}>{t}</button>
        ))}
      </div>
    </div>
  );
}

// gorras: el tipo (ajustable o cerrada) y la talla se eligen por separado
function TallaGorra({ ajuste, talla, alElegirAjuste, alElegirTalla }) {
  const grupo = (nombre, opciones, valor, alElegir) => (
    <div className="gorra-grupo">
      <span className="chips-sub">{nombre}</span>
      <div className="chips" role="group" aria-label={`${nombre} de gorra`}>
        {opciones.map(([v, t]) => (
          <button type="button" key={v} aria-pressed={valor === v} onClick={() => alElegir(v)}>{t}</button>
        ))}
      </div>
    </div>
  );
  return (
    <div className="chips-talla">
      <p className="chips-et">Gorras y buckets</p>
      <div className="chips-gorra">
        {grupo("Tipo", AJUSTES_GORRA, ajuste, alElegirAjuste)}
        {grupo("Talla", TALLAS_GORRA, talla, alElegirTalla)}
      </div>
    </div>
  );
}

export function MisDatos({ perfil, alGuardar }) {
  const inicial = (p) => ({
    nombre: p.nombre || "", telefono: p.telefono || "", fechaNacimiento: p.fechaNacimiento || "",
    tipoDocumento: p.tipoDocumento || "", numeroDocumento: p.numeroDocumento || "",
    tallaSuperior: p.tallaSuperior || "", tallaInferior: p.tallaInferior || "",     // "UNICA" era la opción antigua: equivale a ajustable sin talla
    tallaGorra: p.tallaGorra === "UNICA" ? "" : p.tallaGorra || "",
    ajusteGorra: p.ajusteGorra || (p.tallaGorra === "UNICA" ? "AJUSTABLE" : ""),
    novedadesCorreo: !!p.novedadesCorreo, novedadesWhatsapp: !!p.novedadesWhatsapp,
  });
  const [d, setD] = useState(() => inicial(perfil));
  const [err, setErr] = useState({});
  const [msj, setMsj] = useState(null);
  const [guardado, setGuardado] = useState(0); // >0 muestra el aviso flotante de "guardado"
  const cerrarGuardado = useCallback(() => setGuardado(0), []);
  const [enviando, setEnviando] = useState(false);
  const hoy = new Date().toISOString().slice(0, 10);

  const cambiar = (k) => (e) => {
    const v = e.target.type === "checkbox" ? e.target.checked : e.target.value;
    setD((x) => ({ ...x, [k]: v }));
    setErr((x) => ({ ...x, [k]: undefined }));
    setMsj(null);
  };
  // tocar la talla elegida otra vez la quita
  const talla = (k) => (v) => { setD((x) => ({ ...x, [k]: x[k] === v ? "" : v })); setMsj(null); };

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
      setMsj(null);
      setGuardado(Date.now());
    } catch (er) {
      setGuardado(0);
      setMsj({ tipo: "mal", t: mensajeDeError(er, "No pudimos guardar tus datos.") });
    } finally {
      setEnviando(false);
    }
  };

  return (
    <form className="tarjeta-form perfil-form" onSubmit={enviar} noValidate>
      <h2>Mis datos</h2>
      <p className="ayuda-form">Con estos datos llenamos más rápido tus pedidos. Solo tú y el equipo que despacha los ven.</p>

      <section className="datos-bloque">
        <h3><svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="12" cy="8" r="4" /><path d="M4 21c1.5-4 4.5-6 8-6s6.5 2 8 6" /></svg>Tus datos</h3>
        <div className="perfil-rejilla">
          <Campo id="p-nombre" etiqueta="Nombre completo" error={err.nombre}>
            <input id="p-nombre" autoComplete="name" value={d.nombre} onChange={cambiar("nombre")} maxLength={80} aria-invalid={!!err.nombre} aria-describedby="e-p-nombre" />
          </Campo>
          <Campo id="p-correo" etiqueta="Correo" ayuda="Para cambiarlo escríbenos: lo confirmamos antes por seguridad.">
            <span className="campo-bloqueado">
              <input id="p-correo" value={perfil.correo} readOnly aria-describedby="e-p-correo" />
              <svg viewBox="0 0 24 24" aria-hidden="true"><rect x="5" y="11" width="14" height="10" rx="2" /><path d="M8 11V8a4 4 0 0 1 8 0v3" /></svg>
            </span>
          </Campo>
          <Campo id="p-tel" etiqueta="Celular" error={err.telefono} ayuda="Opcional. Para avisarte del envío.">
            <input id="p-tel" type="tel" autoComplete="tel" inputMode="tel" placeholder="300 123 4567" value={d.telefono} onChange={cambiar("telefono")} maxLength={18} aria-invalid={!!err.telefono} aria-describedby="e-p-tel" />
          </Campo>
          <Campo id="p-nac" etiqueta="Fecha de nacimiento" error={err.fechaNacimiento} ayuda="Opcional.">
            <input id="p-nac" type="date" autoComplete="bday" max={hoy} value={d.fechaNacimiento} onChange={cambiar("fechaNacimiento")} aria-invalid={!!err.fechaNacimiento} aria-describedby="e-p-nac" />
          </Campo>
        </div>
      </section>

      <section className="datos-bloque">
        <h3><svg viewBox="0 0 24 24" aria-hidden="true"><rect x="3" y="5" width="18" height="14" rx="2" /><circle cx="9" cy="11" r="2.2" /><path d="M5.8 16c.6-1.6 1.8-2.4 3.2-2.4s2.6.8 3.2 2.4M14.5 10h4M14.5 13.5h3" /></svg>Documento <small>Opcional, para la factura</small></h3>
        <div className="perfil-rejilla">
          <Campo id="p-tipo" etiqueta="Tipo de documento" error={err.tipoDocumento}>
            <select id="p-tipo" value={d.tipoDocumento} onChange={cambiar("tipoDocumento")} aria-describedby="e-p-tipo">
              <option value="">Sin documento</option>
              {TIPOS_DOCUMENTO.map(([v, t]) => <option key={v} value={v}>{t}</option>)}
            </select>
          </Campo>
          <Campo id="p-doc" etiqueta="Número de documento" error={err.numeroDocumento} ayuda={d.tipoDocumento ? "" : "Primero elige el tipo."}>
            <input id="p-doc" inputMode="numeric" value={d.numeroDocumento} onChange={cambiar("numeroDocumento")} maxLength={20} disabled={!d.tipoDocumento} aria-invalid={!!err.numeroDocumento} aria-describedby="e-p-doc" />
          </Campo>
        </div>
      </section>

      <section className="datos-bloque">
        <h3><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 7a2 2 0 1 1 2-2M12 7v2L3 16a1 1 0 0 0 .6 1.8h16.8A1 1 0 0 0 21 16l-9-7" /></svg>Mis tallas <small>Para tenerlas a mano cuando compres</small></h3>
        <ChipsTalla etiqueta="Camisetas y buzos" opciones={TALLAS_SUPERIOR.map((t) => [t, t])} valor={d.tallaSuperior} alElegir={talla("tallaSuperior")} />
        <TallaGorra ajuste={d.ajusteGorra} talla={d.tallaGorra} alElegirAjuste={talla("ajusteGorra")} alElegirTalla={talla("tallaGorra")} />
        <ChipsTalla etiqueta="Pantalones" opciones={TALLAS_INFERIOR.map((t) => [t, t])} valor={d.tallaInferior} alElegir={talla("tallaInferior")}
          pronto="Aún no vendemos pantalones. Guarda tu talla y te tenemos en cuenta cuando lleguen." />
      </section>

      <section className="datos-bloque">
        <h3><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M6 16V11a6 6 0 0 1 12 0v5l2 2H4zM10 20a2 2 0 0 0 4 0" /></svg>Novedades</h3>
        <label className="interruptor">
          <input type="checkbox" checked={d.novedadesCorreo} onChange={cambiar("novedadesCorreo")} />
          <span className="pista" aria-hidden="true" />
          <span className="txt"><b>Por correo</b><small>Lanzamientos de nuevas ediciones.</small></span>
        </label>
        <label className="interruptor">
          <input type="checkbox" checked={d.novedadesWhatsapp} onChange={cambiar("novedadesWhatsapp")} />
          <span className="pista" aria-hidden="true" />
          <span className="txt"><b>Por WhatsApp</b><small>Avisos al celular (necesitamos tu número).</small></span>
        </label>
        <p className="ayuda-form">Puedes quitar la autorización cuando quieras. Los avisos de tus pedidos llegan igual.</p>
      </section>

      {msj && <Mensaje tipo={msj.tipo}>{msj.t}</Mensaje>}
      {guardado > 0 && <AvisoFlotante key={guardado} titulo="Guardado" alCerrar={cerrarGuardado}>Tus datos quedaron actualizados.</AvisoFlotante>}
      <button className="btn negro" disabled={enviando} aria-busy={enviando}>{enviando ? "UN MOMENTO…" : "GUARDAR CAMBIOS"}</button>
      {perfil.fechaRegistro && <p className="perfil-desde">Parte de Origin Crow desde el {fechaCorta(perfil.fechaRegistro)}.</p>}
    </form>
  );
}

// ------------------------------------------------------------------ direcciones

const DIR_VACIA = { alias: "Casa", destinatario: "", telefono: "", departamento: "Antioquia", ciudad: "", direccion: "", detalle: "", barrio: "", indicaciones: "", predeterminada: false };

// nombres frecuentes de una dirección; "Otro" deja escribir el que quiera (se puede pegar)
const ALIAS_FIJOS = ["Casa", "Oficina"];

function FormDireccion({ inicial, alGuardar, alCancelar }) {
  const [d, setD] = useState({ ...DIR_VACIA, ...inicial });
  const [aliasOtro, setAliasOtro] = useState(() => !ALIAS_FIJOS.includes({ ...DIR_VACIA, ...inicial }.alias));
  const [err, setErr] = useState({});
  const [error, setError] = useState("");
  const [enviando, setEnviando] = useState(false);
  const cambiar = (k) => (e) => {
    const v = e.target.type === "checkbox" ? e.target.checked : e.target.value;
    // al cambiar de departamento, la ciudad elegida ya no aplica
    setD((x) => ({ ...x, [k]: v, ...(k === "departamento" ? { ciudad: "" } : {}) }));
    setErr((x) => ({ ...x, [k]: undefined }));
  };
  const poner = (k) => (v) => cambiar(k)({ target: { value: v } });
  const enviar = async (e) => {
    e.preventDefault();
    const x = {};
    if (!d.alias.trim()) x.alias = "Escribe un nombre, por ejemplo Casa de mi mamá.";
    if (d.destinatario.trim().length < 2) x.destinatario = "Escribe quién recibe.";
    if (!TELEFONO.test(d.telefono.trim())) x.telefono = "Escribe un celular válido.";
    if (d.ciudad.trim().length < 3) x.ciudad = "Elige la ciudad o escríbela en \"Otra\".";
    if (d.direccion.trim().length < 5) x.direccion = "Completa la dirección: tipo de vía, número, cruce y placa.";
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
        <Campo id="d-alias-tipo" etiqueta="Nombre" error={aliasOtro ? undefined : err.alias}>
          <select id="d-alias-tipo" value={aliasOtro ? "Otro" : d.alias}
            onChange={(e) => {
              const v = e.target.value;
              setAliasOtro(v === "Otro");
              setD((x) => ({ ...x, alias: v === "Otro" ? "" : v }));
              setErr((x) => ({ ...x, alias: undefined }));
            }}>
            {ALIAS_FIJOS.map((t) => <option key={t}>{t}</option>)}
            <option value="Otro">Otro</option>
          </select>
        </Campo>
        {aliasOtro && texto("alias", "¿Cómo la llamamos?", { input: { maxLength: 40, placeholder: "Ej. Casa de mi mamá, Finca", autoFocus: !d.id } })}
        {texto("destinatario", "Quién recibe", { input: { autoComplete: "name", maxLength: 120 } })}
        {texto("telefono", "Celular", { input: { type: "tel", autoComplete: "tel", inputMode: "tel", maxLength: 18 } })}
        <Campo id="d-departamento" etiqueta="Departamento">
          <select id="d-departamento" value={d.departamento} onChange={cambiar("departamento")} autoComplete="address-level1">
            {DEPARTAMENTOS.map((t) => <option key={t}>{t}</option>)}
          </select>
        </Campo>
        <Campo id="d-ciudad" etiqueta="Ciudad o municipio" error={err.ciudad}>
          <SelectorCiudad id="d-ciudad" value={d.ciudad} onChange={poner("ciudad")} departamento={d.departamento} invalido={!!err.ciudad} describedBy="e-d-ciudad" />
        </Campo>
        {texto("barrio", "Barrio", { ayuda: "Opcional.", input: { maxLength: 80 } })}
        <div className="dir-ancho">
          <Campo id="d-direccion" etiqueta="Dirección" error={err.direccion}>
            <CampoDireccion id="d-direccion" value={d.direccion} onChange={poner("direccion")} invalido={!!err.direccion} describedBy="e-d-direccion" />
          </Campo>
        </div>
        {texto("detalle", "Apartamento, torre o interior", { ayuda: "Opcional. Para que el mensajero llegue a tu puerta.", input: { autoComplete: "address-line2", maxLength: 80, placeholder: "Ej. Apto 302, Torre 2" } })}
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
        <button className="btn negro" disabled={enviando} aria-busy={enviando}>{enviando ? "UN MOMENTO…" : "GUARDAR DIRECCIÓN"}</button>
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
          <img className="vacio-ilus" src="/img/cuervo/cuervo-direccion.webp" alt="" width="160" height="126" />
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



export function Sesiones() {
  const [msj, setMsj] = useState(null);
  const [enviando, setEnviando] = useState(false);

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
      <button className="btn linea" onClick={cerrarTodas} disabled={enviando} aria-busy={enviando}>{enviando ? "UN MOMENTO…" : "CERRAR SESIÓN EN LOS DEMÁS DISPOSITIVOS"}</button>
    </div>
  );
}

/* tipo de evento → clase de color e ícono de la línea de tiempo */
const claseEvento = (tipo) => /FALLIDO|BLOQUEO|BLOQUEADO/.test(tipo) ? "alerta" : /CLAVE|RECUPERAR|CORREO/.test(tipo) ? "cuenta" : /LOGIN/.test(tipo) ? "entrada" : "otro";
const ICONO_EVENTO = {
  alerta: <path d="M12 8v5M12 16.5v.5M10.3 3.9 2.6 17.5A2 2 0 0 0 4.3 20.5h15.4a2 2 0 0 0 1.7-3L13.7 3.9a2 2 0 0 0-3.4 0Z" />,
  cuenta: <><rect x="5" y="11" width="14" height="10" rx="2" /><path d="M8 11V8a4 4 0 0 1 8 0v3" /></>,
  entrada: <path d="M10 17l5-5-5-5M15 12H3M14 4h5a1 1 0 0 1 1 1v14a1 1 0 0 1-1 1h-5" />,
  otro: <circle cx="12" cy="12" r="3" />,
};

/** Actividad reciente de la cuenta, como panel lateral: resumen arriba y línea de tiempo con colores. */
export function Actividad() {
  const [actividad, setActividad] = useState(null);
  useEffect(() => { apiClient.get("/api/auth/perfil/actividad").then((r) => setActividad(r.data)).catch(() => setActividad([])); }, []);
  const fallidos = (actividad || []).filter((a) => claseEvento(a.tipo) === "alerta").length;
  const ultimoIngreso = (actividad || []).find((a) => claseEvento(a.tipo) === "entrada");
  return (
    <aside className="tarjeta-form actividad-panel" aria-label="Actividad reciente de tu cuenta">
      <h2>Actividad reciente</h2>
      {!actividad ? <Cargando /> : !actividad.length ? <p className="ayuda-form">Todavía no hay actividad para mostrar.</p> : (
        <>
          <div className="actividad-resumen">
            {ultimoIngreso && <span className="res-ok"><b>Último ingreso</b>{fechaHora(ultimoIngreso.fecha)}</span>}
            <span className={fallidos ? "res-mal" : "res-ok"}><b>{fallidos ? `${fallidos} intento${fallidos > 1 ? "s" : ""} fallido${fallidos > 1 ? "s" : ""}` : "Sin intentos raros"}</b>{fallidos ? "Revisa si fuiste tú" : "Todo en orden"}</span>
          </div>
          <ol className="linea-actividad">
            {actividad.map((a, i) => {
              const c = claseEvento(a.tipo);
              return (
                <li key={i} className={"ev-" + c}>
                  <span className="ev-ico" aria-hidden="true"><svg viewBox="0 0 24 24">{ICONO_EVENTO[c]}</svg></span>
                  <div>
                    <b>{EVENTOS[a.tipo] || a.tipo.replace(/_/g, " ").toLowerCase()}</b>
                    <small>{fechaHora(a.fecha)}</small>
                    <small>{[a.navegador && navegador(a.navegador), a.ip && "IP " + a.ip].filter(Boolean).join(" · ")}</small>
                  </div>
                </li>
              );
            })}
          </ol>
        </>
      )}
      <p className="ayuda-form">¿Ves algo que no hiciste? Cambia tu contraseña y cierra las demás sesiones.</p>
    </aside>
  );
}

// ------------------------------------------------------------------ privacidad


function DescargarDatos() {
  const [estado, setEstado] = useState(null);
  const bajar = async () => {
    setEstado({ tipo: "info", t: "Preparando tu PDF…" });
    try {
      const [perfil, pedidos, prendas, escaneos] = await Promise.all([
        apiClient.get("/api/auth/perfil/datos"),
        apiClient.get("/api/orders/my").catch(() => ({ data: [] })),
        apiClient.get("/api/my-garments").catch(() => ({ data: [] })),
        apiClient.get("/api/my-garments/scans").catch(() => ({ data: [] })),
      ]);
      const { descargarPdfDatos } = await import("../../lib/pdfDatos");
      await descargarPdfDatos({ datos: perfil.data, pedidos: pedidos.data, prendas: prendas.data, escaneos: escaneos.data });
      setEstado({ tipo: "ok", t: "Descargamos un PDF con tus datos. Búscalo en tus descargas." });
    } catch (e) {
      setEstado({ tipo: "mal", t: mensajeDeError(e, "No pudimos preparar el archivo.") });
    }
  };
  return (
    <div className="tarjeta-form">
      <h2>Descargar mis datos</h2>
      <p className="ayuda-form">Un PDF fácil de leer con tu perfil, direcciones, pedidos, prendas vinculadas, prendas escaneadas y la actividad de tu cuenta.</p>
      {estado && estado.tipo !== "info" && <Mensaje tipo={estado.tipo}>{estado.t}</Mensaje>}
      <button className="btn linea" onClick={bajar} disabled={estado?.tipo === "info"} aria-busy={estado?.tipo === "info"}>{estado?.tipo === "info" ? "PREPARANDO EL PDF…" : "DESCARGAR PDF"}</button>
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
            <button className="btn peligro" disabled={enviando} aria-busy={enviando}>{enviando ? "ELIMINANDO…" : "ELIMINAR MI CUENTA"}</button>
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
