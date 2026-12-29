import { useEffect, useRef, useState } from "react";
import { Link } from "react-router-dom";
import { entrarConFacebook, pintarGoogle } from "../lib/social";

const G = (
  <svg viewBox="0 0 48 48" aria-hidden="true"><path fill="#FFC107" d="M43.6 20.5H42V20H24v8h11.3C33.7 32.7 29.2 36 24 36c-6.6 0-12-5.4-12-12s5.4-12 12-12c3.1 0 5.8 1.2 7.9 3.1l5.7-5.7C34 6.1 29.3 4 24 4 12.9 4 4 12.9 4 24s8.9 20 20 20 20-8.9 20-20c0-1.3-.1-2.4-.4-3.5z" /><path fill="#FF3D00" d="m6.3 14.7 6.6 4.8C14.7 15.1 19 12 24 12c3.1 0 5.8 1.2 7.9 3.1l5.7-5.7C34 6.1 29.3 4 24 4 16.3 4 9.7 8.3 6.3 14.7z" /><path fill="#4CAF50" d="M24 44c5.2 0 9.9-2 13.4-5.2l-6.2-5.2C29.2 35.1 26.7 36 24 36c-5.2 0-9.6-3.3-11.3-8l-6.5 5C9.5 39.6 16.2 44 24 44z" /><path fill="#1976D2" d="M43.6 20.5H42V20H24v8h11.3c-.8 2.2-2.2 4.2-4.1 5.6l6.2 5.2C37 39.2 44 34 44 24c0-1.3-.1-2.4-.4-3.5z" /></svg>
);
const F = (
  <svg viewBox="0 0 24 24" aria-hidden="true"><path fill="#fff" d="M15.12 5.32H17V2.14A26 26 0 0 0 14.26 2c-2.72 0-4.58 1.66-4.58 4.7v2.62H6.61v3.56h3.07V22h3.68v-9.12h3.06l.46-3.56h-3.52V7.05c0-1.03.28-1.73 1.76-1.73z" /></svg>
);

/** "O ingresa con" Facebook y Google. alEntrar recibe la sesión ya guardada. */
export default function BotonesSociales({ alEntrar, alError }) {
  const caja = useRef(null);
  const [ocupado, setOcupado] = useState(false);

  useEffect(() => {
    let vivo = true;
    pintarGoogle(caja.current, {
      alEntrar: (s) => vivo && alEntrar(s),
      alFallar: (m) => vivo && alError(m),
    }).catch(() => {});
    return () => { vivo = false; };
    // solo al montar: Google pinta su propio botón una vez
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const facebook = async () => {
    setOcupado(true);
    try {
      alEntrar(await entrarConFacebook());
    } catch (e) {
      alError(e.pronto ? "Muy pronto podrás entrar con Facebook. Por ahora usa tu correo." : e.message);
    } finally {
      setOcupado(false);
    }
  };

  return (
    <div className="sociales">
      <p className="sociales-o"><span>O ingresa con</span></p>
      <div className="sociales-fila">
        <div className="social">
          <button type="button" className="social-circ fb" onClick={facebook} disabled={ocupado} aria-label="Entrar con Facebook">{F}</button>
          <span>Facebook</span>
        </div>
        <div className="social">
          <div className="social-g" ref={caja}>
            <button type="button" className="social-circ g" aria-label="Entrar con Google"
              onClick={() => alError("Muy pronto podrás entrar con Google. Por ahora usa tu correo.")}>{G}</button>
          </div>
          <span>Google</span>
        </div>
      </div>
      <p className="sociales-legal">Al entrar con Facebook o Google aceptas los <Link to="/terminos" target="_blank">términos</Link> y autorizas el tratamiento de tus datos según la <Link to="/privacidad" target="_blank">política de privacidad</Link>.</p>
    </div>
  );
}
