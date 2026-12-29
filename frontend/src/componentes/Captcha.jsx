/* Verificación "no soy un robot" con Cloudflare Turnstile.
 * La clave pública llega de GET /api/auth/social/config (campo "captcha"); si no está configurada,
 * no se pinta nada y el formulario funciona igual (el servidor tampoco la pide).
 * El token sirve una sola vez: después de cada envío hay que llamar a reiniciar(). */
import { forwardRef, useEffect, useImperativeHandle, useRef, useState } from "react";
import { configSocial } from "../lib/social";

const SCRIPT = "https://challenges.cloudflare.com/turnstile/v0/api.js?render=explicit";
let carga = null;
function cargarTurnstile() {
  if (window.turnstile) return Promise.resolve(window.turnstile);
  if (!carga) {
    carga = new Promise((ok, mal) => {
      const s = document.createElement("script");
      s.src = SCRIPT; s.async = true; s.defer = true;
      s.onload = () => (window.turnstile ? ok(window.turnstile) : mal(new Error("Turnstile no cargó")));
      s.onerror = () => { carga = null; mal(new Error("Turnstile no cargó")); };
      document.head.appendChild(s);
    });
  }
  return carga;
}

/** alCambiar({ activo, token }): activo=false si la verificación está apagada en el servidor. */
const Captcha = forwardRef(function Captcha({ alCambiar, error, tema = "light" }, ref) {
  const caja = useRef(null);
  const id = useRef(null);
  const aviso = useRef(alCambiar);
  aviso.current = alCambiar;
  const [estado, setEstado] = useState("cargando");

  useImperativeHandle(ref, () => ({
    reiniciar() {
      if (window.turnstile && id.current != null) {
        window.turnstile.reset(id.current);
        aviso.current({ activo: true, token: "" });
      }
    },
  }), []);

  useEffect(() => {
    let vivo = true;
    configSocial().then((c) => {
      if (!vivo) return;
      if (!c.captcha) { setEstado("apagado"); aviso.current({ activo: false, token: "" }); return; }
      aviso.current({ activo: true, token: "" });
      cargarTurnstile().then((t) => {
        if (!vivo || !caja.current) return;
        id.current = t.render(caja.current, {
          sitekey: c.captcha,
          language: "es",
          theme: tema,
          size: "flexible",
          callback: (token) => aviso.current({ activo: true, token }),
          "expired-callback": () => aviso.current({ activo: true, token: "" }),
          "error-callback": () => aviso.current({ activo: true, token: "" }),
        });
        setEstado("listo");
      }).catch(() => vivo && setEstado("sin-red"));
    });
    return () => {
      vivo = false;
      if (window.turnstile && id.current != null) { try { window.turnstile.remove(id.current); } catch { /* ya no está */ } }
      id.current = null;
    };
  }, []); // eslint-disable-line react-hooks/exhaustive-deps

  if (estado === "apagado") return null;
  return (
    <div className={"campo-captcha" + (error ? " con-error" : "")}>
      <div ref={caja} className="captcha-caja" aria-label="Verificación de que no eres un robot" />
      {estado === "cargando" && <p className="captcha-nota">Cargando la verificación…</p>}
      {estado === "sin-red" && <p className="captcha-nota">No pudimos cargar la verificación. Revisa tu conexión y recarga la página.</p>}
      {error && <small role="alert">{error}</small>}
    </div>
  );
});

export default Captcha;

/** Mensaje de error cuando falta marcar la casilla. */
export const FALTA_CAPTCHA = "Confirma que no eres un robot.";

/** null mientras carga; true si el servidor pide la verificación anti-robots. */
export function useCaptchaActivo() {
  const [activo, setActivo] = useState(null);
  useEffect(() => {
    let vivo = true;
    configSocial().then((c) => vivo && setActivo(!!c.captcha));
    return () => { vivo = false; };
  }, []);
  return activo;
}

/**
 * Paso intermedio "¡Ya casi estamos!": después de llenar el formulario se marca la casilla
 * y, al pasar, se envía solo. alToken(token) recibe el token de un solo uso.
 */
export function PasoRobot({ titulo, error, alToken, alVolver, oscuro = false }) {
  const usado = useRef(false);
  return (
    <div className={"paso-robot" + (oscuro ? " oscuro" : "")} aria-live="polite">
      {titulo && <p className="paso-robot-titulo">{titulo}</p>}
      <h2>¡Ya casi estamos!</h2>
      <p>Completa una verificación de seguridad para continuar. Marca la casilla de abajo.</p>
      <Captcha tema={oscuro ? "dark" : "light"} alCambiar={(c) => { if (c.token && !usado.current) { usado.current = true; alToken(c.token); } }} error={error} />
      <button type="button" className="paso-robot-volver" onClick={alVolver}>
        <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M15 6l-6 6 6 6" /></svg>
        Volver
      </button>
    </div>
  );
}
