import { useEffect, useRef, useState } from "react";
import { zonaSegura, sinAutocorregir } from "../lib/sinCopiar";
import { Link, useNavigate, useSearchParams } from "react-router-dom";
import Marco, { Mensaje } from "../componentes/Marco";
import BotonesSociales from "../componentes/BotonesSociales";
import CampoClave from "../componentes/CampoClave";
import Captcha, { FALTA_CAPTCHA, PasoRobot, useCaptchaActivo } from "../componentes/Captcha";
import { esCaptcha, esSinVerificar, guardarPendiente } from "../lib/verificacion";
import { useSesion } from "../contexto/SesionContext";
import apiClient, { mensajeDeError } from "../api/apiClient";
import EscanerQR from "../componentes/EscanerQR";
import { fotoDe, productosPorId } from "../api/tienda";
import { guardarSesion } from "../lib/sesion";
import { ESTADOS_PEDIDO, fechaCorta, fechaHora, pesos, refPedido, tituloPedido } from "../lib/formato";
import { AVISO_ELIMINADA, Actividad, Direcciones, MisDatos, Privacidad, Sesiones, usePerfil } from "./cuenta/Perfil";

// límites fijos para que la validación no se vuelva lenta con textos raros (ReDoS)
const CORREO_VALIDO = /^[^\s@]{1,64}@[^\s@.]{1,63}(\.[^\s@.]{1,63})+$/;

/** Solo deja volver a rutas internas (evita redirecciones a otros sitios). */
function destinoSeguro(valor) {
  return valor && valor.startsWith("/") && !valor.startsWith("//") ? valor : null;
}

/** "¿Olvidaste tu contraseña?": pide el correo y manda el enlace. */
function Recuperar({ correoInicial, alVolver }) {
  const [correo, setCorreo] = useState(correoInicial || "");
  const [error, setError] = useState("");
  const [listo, setListo] = useState(false);
  const [enviando, setEnviando] = useState(false);
  const [captcha, setCaptcha] = useState({ activo: false, token: "" });
  const [errCaptcha, setErrCaptcha] = useState("");
  const refCaptcha = useRef(null);
  const enviar = async (e) => {
    e.preventDefault();
    setError(""); setErrCaptcha("");
    if (!CORREO_VALIDO.test(correo.trim())) { setError("Escribe un correo válido, por ejemplo tu@correo.com."); return; }
    if (captcha.activo && !captcha.token) { setErrCaptcha(FALTA_CAPTCHA); return; }
    setEnviando(true);
    try {
      await apiClient.post("/api/auth/password/forgot", { correo: correo.trim(), captcha: captcha.token || undefined });
      setListo(true);
    } catch (err) {
      if (esCaptcha(err)) setErrCaptcha(mensajeDeError(err));
      else setError(mensajeDeError(err, "No pudimos enviar el enlace. Inténtalo de nuevo."));
    } finally {
      refCaptcha.current?.reiniciar();
      setEnviando(false);
    }
  };
  return (
    <form className="tarjeta-form" onSubmit={enviar} noValidate>
      <h2>Recuperar contraseña</h2>
      {listo ? (
        <>
          <Mensaje tipo="info" titulo="Solicitud recibida">Si {correo.trim()} tiene una cuenta en Origin Crow, en unos minutos te llega un enlace para crear una contraseña nueva (sirve una sola vez durante 30 minutos; mira también en spam o promociones). Si no te llega, revisa que el correo esté bien escrito. Por seguridad no decimos qué correos están registrados, así nadie puede averiguar quién tiene cuenta.</Mensaje>
          <button type="button" className="btn negro ancho" onClick={alVolver}>VOLVER A INICIAR SESIÓN</button>
        </>
      ) : (
        <>
          <p className="ayuda-form">Escribe el correo de tu cuenta y te enviamos un enlace para crear una contraseña nueva.</p>
          <div className={"campo" + (error ? " con-error" : "")}>
            <label htmlFor="correo-rec">Correo</label>
            <input {...sinAutocorregir} id="correo-rec" type="email" autoComplete="email" value={correo} onChange={(e) => { setCorreo(e.target.value); setError(""); }} aria-invalid={!!error} aria-describedby="e-correo-rec" autoFocus />
            <small id="e-correo-rec">{error}</small>
          </div>
          <Captcha ref={refCaptcha} alCambiar={(c) => { setCaptcha(c); if (c.token) setErrCaptcha(""); }} error={errCaptcha} />
          <button className="btn negro ancho" disabled={enviando} aria-busy={enviando}>{enviando ? "UN MOMENTO…" : "ENVIAR ENLACE"}</button>
          <button type="button" className="volver-entrar" onClick={alVolver}>Volver a iniciar sesión</button>
        </>
      )}
    </form>
  );
}

function Acceso() {
  const { iniciar, registrar } = useSesion();
  const [params] = useSearchParams();
  const navegar = useNavigate();
  const [modo, setModo] = useState(params.get("modo") === "registro" ? "registro" : "entrar");
  const [datos, setDatos] = useState({ nombre: "", correo: "", password: "" });
  const [autoriza, setAutoriza] = useState(false);
  const [errores, setErrores] = useState({});
  const [error, setError] = useState("");
  const [enviando, setEnviando] = useState(false);
  const volver = destinoSeguro(params.get("volver"));
  const [recuperando, setRecuperando] = useState(params.get("modo") === "recuperar");
  const captchaActivo = useCaptchaActivo();
  const [paso, setPaso] = useState("form"); // form | robot
  const [intento, setIntento] = useState(0);
  const [errCaptcha, setErrCaptcha] = useState("");
  // aviso de una sola vez cuando el cliente acaba de eliminar su cuenta
  const [eliminada] = useState(() => { try { return !!sessionStorage.getItem(AVISO_ELIMINADA); } catch { return false; } });
  useEffect(() => { try { sessionStorage.removeItem(AVISO_ELIMINADA); } catch { /* modo privado */ } }, []);

  const cambiar = (campo) => (e) => {
    setDatos((d) => ({ ...d, [campo]: e.target.value }));
    setErrores((x) => ({ ...x, [campo]: undefined }));
  };

  const validar = () => {
    const e = {};
    if (modo === "registro" && datos.nombre.trim().length < 2) e.nombre = "Escribe tu nombre.";
    if (!CORREO_VALIDO.test(datos.correo.trim())) e.correo = "Escribe un correo válido, por ejemplo tu@correo.com.";
    if (modo === "registro" && datos.password.length < 8) e.password = "La contraseña debe tener al menos 8 caracteres.";
    if (modo === "entrar" && !datos.password) e.password = "Escribe tu contraseña.";
    if (modo === "registro" && !autoriza) e.autoriza = "Para crear la cuenta debes aceptar los términos y autorizar el tratamiento de tus datos.";
    setErrores(e);
    return Object.keys(e).length === 0;
  };

  // tokenRobot llega del paso "¡Ya casi estamos!"; cada intento necesita uno nuevo
  const enviar = async (e, tokenRobot) => {
    if (e) e.preventDefault();
    setError("");
    if (!validar()) return;
    if (captchaActivo && !tokenRobot) { setErrCaptcha(""); setIntento((n) => n + 1); setPaso("robot"); return; }
    setEnviando(true);
    try {
      if (modo === "registro") {
        const r = await registrar(datos, tokenRobot);
        guardarPendiente(r.correo);
        navegar("/verifica-tu-correo", { state: { correo: r.correo, recienCreada: true } });
        return;
      }
      await iniciar(datos.correo, datos.password, tokenRobot);
      if (volver) navegar(volver, { replace: true });
    } catch (err) {
      const s = err.response?.status;
      if (esSinVerificar(err)) {
        const correo = err.response.data.correo || datos.correo.trim();
        guardarPendiente(correo);
        navegar("/verifica-tu-correo", { state: { correo, desdeLogin: true } });
        return;
      }
      if (esCaptcha(err)) { setErrCaptcha(mensajeDeError(err)); setIntento((n) => n + 1); setPaso("robot"); return; }
      setPaso("form");
      setError(modo === "entrar" && (s === 400 || s === 401)
        ? "El correo o la contraseña no coinciden."
        : mensajeDeError(err));
    } finally {
      setEnviando(false);
    }
  };

  return (
    <section className="acceso wrap" {...zonaSegura}>
      <div className="acceso-texto">
        <p className="sobre">MI CUENTA</p>
        <h1 className="titulo">{modo === "registro" ? "Crea tu cuenta" : "Hola de nuevo"}</h1>
        <p className="bajada">Con tu cuenta pagas tus pedidos, ves en qué van y vinculas a tu nombre las prendas que compras: nadie más puede reclamarlas.</p>
        {volver === "/pagar" && <Mensaje tipo="info" titulo="Inicia sesión para pagar">Tu bolsa te espera tal como la dejaste.</Mensaje>}
        {eliminada && <Mensaje tipo="ok" titulo="Eliminamos tu cuenta">Borramos tus datos personales y cerramos tu sesión en todos lados. Gracias por haber sido parte de Origin Crow.</Mensaje>}
      </div>
      {recuperando ? <Recuperar correoInicial={datos.correo} alVolver={() => setRecuperando(false)} /> : paso === "robot" ? (
        <div className="tarjeta-form">
          {enviando ? (
            <div className="paso-robot"><h2>{modo === "registro" ? "Creando tu cuenta…" : "Entrando…"}</h2><div className="cargando-lista" aria-busy="true"><i /><i /><i /></div></div>
          ) : (
            <PasoRobot key={intento} titulo={modo === "registro" ? "Crea tu cuenta" : "Iniciar sesión"} error={errCaptcha}
              alToken={(t) => enviar(null, t)} alVolver={() => { setPaso("form"); setErrCaptcha(""); }} />
          )}
        </div>
      ) : (
      <form className="tarjeta-form" onSubmit={enviar} noValidate>
        <div className="pestanas" role="tablist">
          <button type="button" role="tab" aria-selected={modo === "entrar"} onClick={() => { setModo("entrar"); setErrores({}); setError(""); }}>Iniciar sesión</button>
          <button type="button" role="tab" aria-selected={modo === "registro"} onClick={() => { setModo("registro"); setErrores({}); setError(""); }}>Crear cuenta</button>
        </div>
        {modo === "registro" && (
          <div className={"campo" + (errores.nombre ? " con-error" : "")}>
            <label htmlFor="nombre">Nombre</label>
            <input {...sinAutocorregir} id="nombre" autoComplete="name" value={datos.nombre} onChange={cambiar("nombre")} aria-invalid={!!errores.nombre} aria-describedby="e-nombre" />
            <small id="e-nombre">{errores.nombre}</small>
          </div>
        )}
        <div className={"campo" + (errores.correo ? " con-error" : "")}>
          <label htmlFor="correo">Correo</label>
          <input {...sinAutocorregir} id="correo" type="email" autoComplete="email" value={datos.correo} onChange={cambiar("correo")} aria-invalid={!!errores.correo} aria-describedby="e-correo" />
          <small id="e-correo">{errores.correo}</small>
        </div>
        <CampoClave id="password" etiqueta="Contraseña" valor={datos.password} alCambiar={cambiar("password")}
          autoComplete={modo === "registro" ? "new-password" : "current-password"} error={errores.password}
          ayuda={modo === "registro" ? "Mínimo 8 caracteres." : ""}
          extra={modo === "entrar" ? <button type="button" className="link-olvide" onClick={() => setRecuperando(true)}>¿Olvidaste tu contraseña?</button> : null} />
        {modo === "registro" && (
          <div className={"campo-check" + (errores.autoriza ? " con-error" : "")}>
            <label>
              <input type="checkbox" checked={autoriza} onChange={(ev) => { setAutoriza(ev.target.checked); setErrores((x) => ({ ...x, autoriza: undefined })); }} aria-invalid={!!errores.autoriza} aria-describedby="e-autoriza" />
              <span>Acepto los <Link to="/terminos" target="_blank">términos y condiciones</Link> y autorizo a Origin Crow a tratar mis datos personales según la <Link to="/privacidad" target="_blank">política de privacidad</Link>.</span>
            </label>
            <small id="e-autoriza">{errores.autoriza}</small>
          </div>
        )}
        {error && <Mensaje tipo="mal">{error}</Mensaje>}
        <button className="btn negro ancho" disabled={enviando} aria-busy={enviando}>
          {enviando ? "UN MOMENTO…" : modo === "registro" ? "CREAR CUENTA" : "ENTRAR"}
        </button>
        <BotonesSociales
          alEntrar={() => { if (volver) navegar(volver, { replace: true }); }}
          alError={(m) => setError(m)}
        />
      </form>
      )}
    </section>
  );
}

function Pedidos({ productos }) {
  const [pedidos, setPedidos] = useState(null);
  const [error, setError] = useState("");

  useEffect(() => {
    apiClient.get("/api/orders/my")
      .then((r) => setPedidos(r.data || []))
      .catch((e) => setError(mensajeDeError(e, "No pudimos cargar tus pedidos.")));
  }, []);

  if (error) return <Mensaje tipo="mal" titulo="Sin pedidos por ahora">{error}</Mensaje>;
  if (!pedidos) return <div className="cargando-lista" aria-busy="true"><i /><i /><i /></div>;
  if (!pedidos.length) {
    return (
      <div className="vacio-cuenta">
        <img className="vacio-pedido" src="/img/cuervo/cuervo-pedido.webp" alt="" width="124" height="143" />
        <b>Todavía no tienes pedidos</b>
        <p>Cuando compres, aquí ves en qué va cada uno.</p>
        <Link className="btn negro" to="/">VER LA TIENDA</Link>
      </div>
    );
  }
  return (
    <ul className="lista-pedidos">
      {pedidos.map((p) => {
        const estado = ESTADOS_PEDIDO[p.estado] || { texto: p.estado, clase: "info" };
        return (
          <li key={p.id}>
            <Link to={`/pedido/${p.id}`} className="fila-pedido">
              <div className="fotos-mini">
                {p.items.slice(0, 3).map((i) => {
                  const prod = productos.get(i.productId);
                  return <img key={i.id} src={fotoDe(prod?.slug, prod?.media)} alt="" loading="lazy" />;
                })}
              </div>
              <div className="dato">
                <b>{tituloPedido(p)}</b>
                <small><span translate="no">Ref. {refPedido(p)}</span> · {fechaCorta(p.fechaCreacion)}</small>
              </div>
              <span className={"etiqueta-estado est-" + estado.clase}>{estado.texto}</span>
              <b className="monto">{pesos(p.total)}</b>
            </Link>
          </li>
        );
      })}
    </ul>
  );
}

function MisPrendas({ productos }) {
  const [prendas, setPrendas] = useState(null);
  const [error, setError] = useState("");
  const [codigo, setCodigo] = useState("");
  const [vinculo, setVinculo] = useState({ estado: "", texto: "" });
  const [escanear, setEscanear] = useState(false);

  const cargar = () => apiClient.get("/api/my-garments")
    .then((r) => setPrendas(r.data || []))
    .catch((e) => setError(mensajeDeError(e, "No pudimos cargar tus prendas.")));

  useEffect(() => { cargar(); }, []);

  const vincular = async (e, leido) => {
    e?.preventDefault();
    const token = (leido || codigo).trim().toUpperCase();
    if (!/^[A-Z0-9-]{4,60}$/.test(token)) { setVinculo({ estado: "mal", texto: "Escribe el código tal como aparece debajo del QR." }); return; }
    setVinculo({ estado: "cargando", texto: "" });
    try {
      const r = await apiClient.post("/api/my-garments", { token });
      setVinculo({ estado: "ok", texto: `${r.data.productoNombre || "La prenda"} ya está a tu nombre.` });
      setCodigo("");
      cargar();
    } catch (err) {
      setVinculo({ estado: "mal", texto: mensajeDeError(err, "No pudimos vincular la prenda.") });
    }
  };

  return (
    <div className="mis-prendas">
      <form className="vincular-form" onSubmit={vincular}>
        <div className="vincular-cab">
          <b>Vincula una prenda que compraste</b>
          <span>Escanea el QR de la etiqueta interior o escribe el código que está debajo.</span>
        </div>
        <button type="button" className="btn-escanear" onClick={() => setEscanear(true)} disabled={vinculo.estado === "cargando"}>
          <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 8V5a1 1 0 0 1 1-1h3M16 4h3a1 1 0 0 1 1 1v3M20 16v3a1 1 0 0 1-1 1h-3M8 20H5a1 1 0 0 1-1-1v-3M7 12h10" /></svg>
          ESCANEAR QR
        </button>
        <p className="vincular-o"><span>o escribe el código</span></p>
        <label htmlFor="codigoVincular" className="sr-only">Código de la prenda</label>
        <div className="vincular-fila">
          <input id="codigoVincular" translate="no" value={codigo} onChange={(e) => setCodigo(e.target.value)} placeholder="OC-2026-0007-B04D" autoComplete="off" spellCheck="false" />
          <button className="btn negro" disabled={vinculo.estado === "cargando"} aria-busy={vinculo.estado === "cargando"}>{vinculo.estado === "cargando" ? "VINCULANDO…" : "VINCULAR"}</button>
        </div>
        {vinculo.texto && <Mensaje tipo={vinculo.estado === "ok" ? "ok" : "mal"}>{vinculo.texto}</Mensaje>}
        <Link className="vincular-ayuda" to="/#verificar">¿Necesitas ayuda? Mira dónde está el QR y cómo funciona</Link>
      </form>
      {escanear && <EscanerQR titulo="Escanea el QR de tu prenda" alCerrar={() => setEscanear(false)} alLeer={(t) => { setEscanear(false); setCodigo(t); vincular(null, t); }} />}
      {error && <Mensaje tipo="mal">{error}</Mensaje>}
      {!prendas && !error && <div className="cargando-lista" aria-busy="true"><i /><i /></div>}
      {prendas && !prendas.length && (
        <div className="vacio-cuenta">
          <img className="vacio-ilus" src="/img/cuervo/cuervo-prendas.webp" alt="" width="160" height="130" />
          <b>Aún no tienes prendas vinculadas</b>
          <p>Cuando te llegue tu pedido, escanea el QR o escribe su código aquí arriba.</p>
        </div>
      )}
      {prendas && prendas.length > 0 && (
        <ul className="rejilla-prendas">
          {prendas.map((g) => {
            const prod = productos.get(g.productId);
            return (
              <li key={g.id}>
                <Link to={`/verificar/${encodeURIComponent(g.token)}`} className="prenda-mia" aria-label={`${g.productoNombre || "Prenda Origin Crow"}, pieza ${g.numeroEdicion}, ver la ficha`}>
                  <span className="pm-foto">
                    <img src={fotoDe(g.productoSlug || prod?.slug, g.productoMedia || prod?.media)} alt="" loading="lazy" />
                    <span className="sello-mia"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="m5 12.5 4.5 4.5L19 7.5" /></svg>A TU NOMBRE</span>
                    <span className="pm-num">N.º {String(g.numeroEdicion ?? "").padStart(2, "0")}</span>
                  </span>
                  <span className="pm-info">
                    {g.coleccionNombre && <small className="pm-col">{g.coleccionNombre}</small>}
                    <b>{g.productoNombre || "Prenda Origin Crow"}</b>
                    <span className="pm-datos"><span>Talla {g.talla}</span><span>Tuya desde el {fechaCorta(g.fechaVinculacion)}</span></span>
                    <span className="pm-pie"><code>{g.token}</code><span className="pm-ver">Ver ficha<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M5 12h14M13 6l6 6-6 6" /></svg></span></span>
                  </span>
                </Link>
              </li>
            );
          })}
        </ul>
      )}
    </div>
  );
}

function Escaneos() {
  const [escaneos, setEscaneos] = useState(null);
  const [error, setError] = useState("");
  const [escanear, setEscanear] = useState(false);
  const navegar = useNavigate();
  // escanear aquí abre la ficha de la prenda; con la sesión iniciada el escaneo queda en esta lista
  const escaner = escanear && <EscanerQR titulo="Escanea una prenda Origin Crow" alCerrar={() => setEscanear(false)} alLeer={(t) => navegar(`/verificar/${encodeURIComponent(t)}`)} />;
  const botonEscanear = (
    <button type="button" className="btn negro btn-escanear-chico" onClick={() => setEscanear(true)}>
      <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 8V5a1 1 0 0 1 1-1h3M16 4h3a1 1 0 0 1 1 1v3M20 16v3a1 1 0 0 1-1 1h-3M8 20H5a1 1 0 0 1-1-1v-3M7 12h10" /></svg>
      ESCANEAR UN QR
    </button>
  );

  useEffect(() => {
    apiClient.get("/api/my-garments/scans")
      .then((r) => setEscaneos(r.data || []))
      .catch((e) => setError(mensajeDeError(e, "No pudimos cargar tus escaneos.")));
  }, []);

  if (error) return <Mensaje tipo="mal">{error}</Mensaje>;
  if (!escaneos) return <div className="cargando-lista" aria-busy="true"><i /><i /></div>;
  if (!escaneos.length) {
    return (
      <div className="vacio-cuenta">
        <img className="vacio-ilus vacio-lupa" src="/img/cuervo/cuervo-lupa.webp" alt="" width="190" height="130" />
        <b>No has escaneado prendas con tu sesión</b>
        <p>Escanea el QR de cualquier prenda Origin Crow para ver si es original; queda guardado aquí.</p>
        {botonEscanear}
        <Link className="vincular-ayuda claro" to="/#verificar">¿Cómo funciona la verificación?</Link>
        {escaner}
      </div>
    );
  }
  const TEXTO = { AUTENTICA: "Auténtica", INACTIVO: "QR inactivo", NO_ENCONTRADO: "No encontrada" };
  return (
    <>
    <div className="escaneos-cab">{botonEscanear}<Link className="vincular-ayuda claro" to="/#verificar">¿Cómo funciona?</Link></div>
    {escaner}
    <ul className="lista-escaneos">
      {escaneos.map((s) => (
        <li key={s.id}>
          <span className={"punto-resultado " + (s.resultado === "AUTENTICA" ? "res-ok" : "res-mal")} aria-hidden="true" />
          <div>
            <b>{s.productoNombre || (s.resultado === "NO_ENCONTRADO" ? "Código desconocido" : "Prenda Origin Crow")}</b>
            <small>{s.token} · {fechaHora(s.fecha)}</small>
          </div>
          <span className="res-escaneo">{TEXTO[s.resultado] || s.resultado}{s.esMia ? " · tuya" : ""}</span>
        </li>
      ))}
    </ul>
    </>
  );
}

const VISTAS = [["pedidos", "Mis pedidos"], ["prendas", "Mis prendas"], ["escaneos", "Escaneadas"], ["datos", "Mis datos"], ["direcciones", "Direcciones"], ["seguridad", "Seguridad"], ["privacidad", "Privacidad"]];

/** Cambiar la contraseña con la sesión abierta. */
function CambiarClave() {
  const [d, setD] = useState({ actual: "", nueva: "", repetir: "" });
  const [err, setErr] = useState({});
  const [msj, setMsj] = useState(null);
  const [enviando, setEnviando] = useState(false);
  const cambiar = (k) => (e) => { setD((x) => ({ ...x, [k]: e.target.value })); setErr((x) => ({ ...x, [k]: undefined })); setMsj(null); };
  const enviar = async (e) => {
    e.preventDefault();
    const x = {};
    if (!d.actual) x.actual = "Escribe tu contraseña actual.";
    if (d.nueva.length < 8) x.nueva = "La contraseña nueva debe tener al menos 8 caracteres.";
    if (d.repetir !== d.nueva) x.repetir = "Las dos contraseñas no coinciden.";
    setErr(x);
    if (Object.keys(x).length) return;
    setEnviando(true);
    try {
      const r = await apiClient.post("/api/auth/password/change", { actual: d.actual, nueva: d.nueva });
      guardarSesion(r.data); // el token anterior deja de servir: este dispositivo sigue con el nuevo
      setD({ actual: "", nueva: "", repetir: "" });
      setMsj({ tipo: "ok", t: "Cambiamos tu contraseña. En tus otros dispositivos tendrás que volver a entrar." });
    } catch (er) {
      setMsj({ tipo: "mal", t: mensajeDeError(er, "No pudimos cambiar la contraseña.") });
    } finally {
      setEnviando(false);
    }
  };
  return (
    <form className="tarjeta-form cambiar-clave" onSubmit={enviar} noValidate {...zonaSegura}>
      <h2>Cambiar contraseña</h2>
      <CampoClave id="clave-actual" etiqueta="Contraseña actual" valor={d.actual} alCambiar={cambiar("actual")} autoComplete="current-password" error={err.actual} />
      <CampoClave id="clave-nueva" etiqueta="Contraseña nueva" valor={d.nueva} alCambiar={cambiar("nueva")} autoComplete="new-password" error={err.nueva} ayuda="Mínimo 8 caracteres." />
      <CampoClave id="clave-repetir" etiqueta="Repite la contraseña nueva" valor={d.repetir} alCambiar={cambiar("repetir")} autoComplete="new-password" error={err.repetir} />
      {msj && <Mensaje tipo={msj.tipo}>{msj.t}</Mensaje>}
      <button className="btn negro ancho" disabled={enviando} aria-busy={enviando}>{enviando ? "UN MOMENTO…" : "GUARDAR CONTRASEÑA"}</button>
    </form>
  );
}

function Panel() {
  const { usuario, esCliente, salir } = useSesion();
  const [params, setParams] = useSearchParams();
  const vista = VISTAS.some(([v]) => v === params.get("ver")) ? params.get("ver") : "pedidos";
  const [productos, setProductos] = useState(new Map());

  useEffect(() => { productosPorId().then(setProductos); }, []);
  const { perfil, setPerfil, error: perfilError } = usePerfil();
  const nombre = perfil?.nombre || usuario.nombre;

  if (!esCliente) {
    return (
      <section className="wrap panel-cuenta">
        <p className="sobre">MI CUENTA</p>
        <h1 className="titulo">Hola, {usuario.nombre}</h1>
        <Mensaje tipo="aviso" titulo="Esta es una cuenta del equipo">Los pedidos y las prendas vinculadas son para cuentas de cliente. Para comprar, crea una cuenta con otro correo.</Mensaje>
        <CambiarClave />
        <button className="btn linea" onClick={salir} style={{ marginTop: 18 }}>CERRAR SESIÓN</button>
      </section>
    );
  }

  return (
    <section className="wrap panel-cuenta">
      <div className="panel-cabeza">
        <div>
          <p className="sobre">MI CUENTA</p>
          <h1 className="titulo">Hola, {nombre.split(" ")[0]}</h1>
          <p className="bajada">{usuario.correo}</p>
        </div>
        <button className="btn linea" onClick={salir}>CERRAR SESIÓN</button>
      </div>
      <div className="pestanas grandes" role="tablist" aria-label="Secciones de mi cuenta">
        {VISTAS.map(([v, t]) => (
          <button key={v} role="tab" aria-selected={vista === v} onClick={() => setParams({ ver: v }, { replace: true })}>{t}</button>
        ))}
      </div>
      <div role="tabpanel">
        {vista === "pedidos" && <Pedidos productos={productos} />}
        {vista === "prendas" && <MisPrendas productos={productos} />}
        {vista === "escaneos" && <Escaneos />}
        {["datos", "privacidad"].includes(vista) && perfilError && <Mensaje tipo="mal">{perfilError}</Mensaje>}
        {["datos", "privacidad"].includes(vista) && !perfil && !perfilError && <div className="cargando-lista" aria-busy="true"><i /><i /></div>}
        {vista === "datos" && perfil && <MisDatos perfil={perfil} alGuardar={setPerfil} />}
        {vista === "direcciones" && <Direcciones />}
        {vista === "seguridad" && (
          <div className="seguridad-cuenta">
            <div className="seguridad-izq">
              {perfil && !perfil.claveLocal
                ? <Mensaje tipo="info" titulo="Entras con Google o Facebook">Si quieres entrar también con contraseña, cierra sesión y usa «¿Olvidaste tu contraseña?» con tu correo.</Mensaje>
                : <CambiarClave />}
              <Sesiones />
            </div>
            <Actividad />
          </div>
        )}
        {vista === "privacidad" && perfil && <Privacidad perfil={perfil} />}
      </div>
    </section>
  );
}

export default function Cuenta() {
  const { sesion } = useSesion();
  return <Marco>{sesion ? <Panel /> : <Acceso />}</Marco>;
}
