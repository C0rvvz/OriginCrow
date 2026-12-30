import { useEffect, useRef, useState } from "react";
import { zonaSegura, sinAutocorregir } from "../lib/sinCopiar";
import { Link, useLocation } from "react-router-dom";
import Marco, { Mensaje } from "../componentes/Marco";
import CampoClave from "../componentes/CampoClave";
import Captcha, { FALTA_CAPTCHA } from "../componentes/Captcha";
import SobreCorreo from "../componentes/SobreCorreo";
import apiClient, { mensajeDeError } from "../api/apiClient";
import { EMPRESA, falta } from "../lib/empresa";
import { esCaptcha, guardarPendiente, leerPendiente } from "../lib/verificacion";

const CORREO_VALIDO = /^[^\s@]{1,64}@[^\s@.]{1,63}(\.[^\s@.]{1,63})+$/;
const ESPERA = 60;

/** Enlace para escribirnos: WhatsApp si está configurado, si no el correo de la empresa. */
function contacto() {
  if (!falta(EMPRESA.whatsapp)) {
    const texto = encodeURIComponent("Hola, creé mi cuenta en Origin Crow y no he podido confirmar mi correo.");
    return `https://wa.me/${String(EMPRESA.whatsapp).replace(/\D/g, "")}?text=${texto}`;
  }
  if (!falta(EMPRESA.correo)) return `mailto:${EMPRESA.correo}?subject=${encodeURIComponent("No puedo confirmar mi correo")}`;
  return null;
}

/** Pantalla después de crear la cuenta (o de intentar entrar sin confirmar el correo). */
export default function VerificaTuCorreo() {
  const { state } = useLocation();
  const [correo, setCorreo] = useState(() => state?.correo || leerPendiente());
  const [modo, setModo] = useState("inicio"); // inicio | reenviar | cambiar
  const [espera, setEspera] = useState(state?.recienCreada ? ESPERA : 0);
  const [aviso, setAviso] = useState(state?.recienCreada ? null : state?.desdeLogin ? { tipo: "aviso", texto: "Antes de entrar, confirma tu correo con el enlace que te enviamos." } : null);
  const [captcha, setCaptcha] = useState({ activo: false, token: "" });
  const [errCaptcha, setErrCaptcha] = useState("");
  const [enviando, setEnviando] = useState(false);
  const [cambio, setCambio] = useState({ nuevo: "", password: "" });
  const [errCambio, setErrCambio] = useState({});
  const refCaptcha = useRef(null);
  const enlaceContacto = contacto();

  useEffect(() => { if (correo) guardarPendiente(correo); }, [correo]);
  useEffect(() => {
    if (espera <= 0) return undefined;
    const t = setTimeout(() => setEspera((s) => s - 1), 1000);
    return () => clearTimeout(t);
  }, [espera]);

  const falloCaptcha = (er) => {
    refCaptcha.current?.reiniciar();
    if (esCaptcha(er)) { setErrCaptcha(mensajeDeError(er)); return true; }
    return false;
  };

  const reenviar = async () => {
    setAviso(null); setErrCaptcha("");
    if (captcha.activo && !captcha.token) { setErrCaptcha(FALTA_CAPTCHA); return; }
    setEnviando(true);
    try {
      const r = await apiClient.post("/api/auth/email/resend", { correo, captcha: captcha.token || undefined });
      setAviso({ tipo: "ok", texto: r.data?.mensaje || "Te enviamos un enlace nuevo." });
      setEspera(ESPERA);
      setModo("inicio");
    } catch (er) {
      if (!falloCaptcha(er)) setAviso({ tipo: "mal", texto: mensajeDeError(er, "No pudimos reenviar el correo. Intenta en un momento.") });
    } finally {
      refCaptcha.current?.reiniciar();
      setEnviando(false);
    }
  };

  const cambiarCorreo = async (e) => {
    e.preventDefault();
    setAviso(null); setErrCaptcha("");
    const x = {};
    if (!CORREO_VALIDO.test(cambio.nuevo.trim())) x.nuevo = "Escribe un correo válido, por ejemplo tu@correo.com.";
    else if (cambio.nuevo.trim().toLowerCase() === correo.toLowerCase()) x.nuevo = "Ese ya es el correo de tu cuenta.";
    if (!cambio.password) x.password = "Escribe la contraseña de tu cuenta.";
    setErrCambio(x);
    if (Object.keys(x).length) return;
    if (captcha.activo && !captcha.token) { setErrCaptcha(FALTA_CAPTCHA); return; }
    setEnviando(true);
    try {
      const r = await apiClient.post("/api/auth/email/change", {
        correo, password: cambio.password, correoNuevo: cambio.nuevo.trim(), captcha: captcha.token || undefined,
      });
      setCorreo(r.data.correo);
      setCambio({ nuevo: "", password: "" });
      setAviso({ tipo: "ok", texto: "Listo. Te enviamos el enlace a tu correo nuevo." });
      setEspera(ESPERA);
      setModo("inicio");
    } catch (er) {
      if (!falloCaptcha(er)) {
        const s = er.response?.status;
        setAviso({ tipo: "mal", texto: s === 401 ? "La contraseña no coincide." : mensajeDeError(er, "No pudimos cambiar el correo.") });
      }
    } finally {
      refCaptcha.current?.reiniciar();
      setEnviando(false);
    }
  };

  if (!correo) {
    return (
      <Marco>
        <section className="verifica wrap" {...zonaSegura}>
          <div className="verifica-tarjeta">
            <SobreCorreo />
            <h1>Verifica tu correo</h1>
            <p>Abre el enlace que te enviamos al crear tu cuenta. Si no lo encuentras, inicia sesión y te mostramos cómo pedir otro.</p>
            <Link className="btn negro" to="/cuenta">INICIAR SESIÓN</Link>
          </div>
        </section>
      </Marco>
    );
  }

  return (
    <Marco>
      <section className="verifica wrap" {...zonaSegura}>
        <div className="verifica-tarjeta">
          <h1>Verifica tu correo</h1>
          <p className="verifica-texto">Para terminar de crear tu cuenta, confírmala con el enlace que enviamos a <b className="verifica-correo">{correo}</b></p>
          <SobreCorreo />
          {aviso && <Mensaje tipo={aviso.tipo}>{aviso.texto}</Mensaje>}

          {modo === "inicio" && (
            <div className="verifica-opciones">
              <div>
                <p>¿No te llegó a la bandeja de entrada ni a spam?</p>
                <button type="button" className="btn linea" onClick={() => { setAviso(null); setModo("reenviar"); }} disabled={espera > 0}>
                  <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 12a8 8 0 0 1 13.7-5.6L20 9M20 4v5h-5M20 12a8 8 0 0 1-13.7 5.6L4 15M4 20v-5h5" /></svg>
                  {espera > 0 ? `Reenviar en ${espera} s` : "Reenviar correo"}
                </button>
                <button type="button" className="btn linea" onClick={() => { setAviso(null); setModo("cambiar"); }}>
                  <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 20h4L19 9l-4-4L4 16zM14 6l4 4" /></svg>
                  Cambiar correo
                </button>
              </div>
              <div>
                <p>¿No puedes verificarlo?</p>
                {enlaceContacto ? (
                  <a className="btn linea" href={enlaceContacto} target="_blank" rel="noopener noreferrer">
                    <svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="12" cy="12" r="9" /><path d="M9.5 9.5a2.5 2.5 0 1 1 3.5 2.3c-.6.3-1 .8-1 1.4v.3M12 17h.01" /></svg>
                    Escríbenos
                  </a>
                ) : (
                  <Link className="btn linea" to="/aviso-legal">
                    <svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="12" cy="12" r="9" /><path d="M9.5 9.5a2.5 2.5 0 1 1 3.5 2.3c-.6.3-1 .8-1 1.4v.3M12 17h.01" /></svg>
                    Escríbenos
                  </Link>
                )}
              </div>
            </div>
          )}

          {modo === "reenviar" && (
            <div className="verifica-form">
              <p>Te enviamos un enlace nuevo a <b>{correo}</b>. El anterior deja de servir.</p>
              <Captcha ref={refCaptcha} alCambiar={(c) => { setCaptcha(c); if (c.token) setErrCaptcha(""); }} error={errCaptcha} />
              <button type="button" className="btn negro ancho" onClick={reenviar} disabled={enviando} aria-busy={enviando}>{enviando ? "UN MOMENTO…" : "REENVIAR CORREO"}</button>
              <button type="button" className="volver-entrar" onClick={() => setModo("inicio")}>Volver</button>
            </div>
          )}

          {modo === "cambiar" && (
            <form className="verifica-form" onSubmit={cambiarCorreo} noValidate>
              <p>¿Te equivocaste al escribirlo? Pon el correo correcto y la contraseña que elegiste.</p>
              <div className={"campo" + (errCambio.nuevo ? " con-error" : "")}>
                <label htmlFor="correoNuevo">Correo correcto</label>
                <input {...sinAutocorregir} id="correoNuevo" type="email" autoComplete="email" value={cambio.nuevo}
                  onChange={(e) => { setCambio((c) => ({ ...c, nuevo: e.target.value })); setErrCambio((x) => ({ ...x, nuevo: undefined })); }}
                  aria-invalid={!!errCambio.nuevo} aria-describedby="e-correoNuevo" />
                <small id="e-correoNuevo">{errCambio.nuevo}</small>
              </div>
              <CampoClave id="claveCambio" etiqueta="Contraseña" valor={cambio.password} autoComplete="current-password" error={errCambio.password}
                alCambiar={(e) => { setCambio((c) => ({ ...c, password: e.target.value })); setErrCambio((x) => ({ ...x, password: undefined })); }} />
              <Captcha ref={refCaptcha} alCambiar={(c) => { setCaptcha(c); if (c.token) setErrCaptcha(""); }} error={errCaptcha} />
              <button className="btn negro ancho" disabled={enviando} aria-busy={enviando}>{enviando ? "UN MOMENTO…" : "CAMBIAR Y ENVIAR ENLACE"}</button>
              <button type="button" className="volver-entrar" onClick={() => setModo("inicio")}>Volver</button>
            </form>
          )}

          <p className="verifica-pie">¿Ya la confirmaste? <Link to="/cuenta">Inicia sesión</Link></p>
        </div>
      </section>
    </Marco>
  );
}
