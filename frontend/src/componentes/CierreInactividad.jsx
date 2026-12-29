import { useEffect, useRef, useState } from "react";

const EVENTOS = ["pointerdown", "pointermove", "keydown", "wheel", "touchstart", "scroll"];

/**
 * Cierra la sesión tras un tiempo sin uso. Avisa 30 s antes con un cuadro "¿Sigues ahí?".
 * La última actividad se comparte entre pestañas, así una pestaña olvidada no cierra a quien trabaja en otra.
 */
export default function CierreInactividad({ minutos, alCerrar, clave = "oc-actividad" }) {
  const [quedan, setQuedan] = useState(null);
  const ultima = useRef(Date.now());

  useEffect(() => {
    const limite = minutos * 60000;
    const marcar = () => {
      ultima.current = Date.now();
      try { localStorage.setItem(clave, String(ultima.current)); } catch { /* modo privado */ }
    };
    marcar();
    let ultimoMovimiento = 0;
    const alMover = (e) => {
      if (e.type === "pointermove" || e.type === "scroll") { if (Date.now() - ultimoMovimiento < 5000) return; ultimoMovimiento = Date.now(); }
      marcar();
      setQuedan(null);
    };
    EVENTOS.forEach((t) => window.addEventListener(t, alMover, { passive: true }));
    const otraPestana = (e) => { if (e.key === clave) { ultima.current = Number(e.newValue) || Date.now(); setQuedan(null); } };
    window.addEventListener("storage", otraPestana);
    const reloj = setInterval(() => {
      const resto = limite - (Date.now() - ultima.current);
      if (resto <= 0) { clearInterval(reloj); alCerrar(); }
      else if (resto <= 30000) setQuedan(Math.ceil(resto / 1000));
    }, 1000);
    return () => {
      EVENTOS.forEach((t) => window.removeEventListener(t, alMover));
      window.removeEventListener("storage", otraPestana);
      clearInterval(reloj);
    };
  }, [minutos, alCerrar, clave]);

  if (quedan == null) return null;
  return (
    <div className="inactivo-velo" role="alertdialog" aria-labelledby="inactivo-t" aria-describedby="inactivo-d">
      <div className="inactivo-caja">
        <b id="inactivo-t">¿Sigues ahí?</b>
        <p id="inactivo-d">Por seguridad cerraremos la sesión en {quedan} s.</p>
        <button className="inactivo-btn" onClick={() => { ultima.current = Date.now(); setQuedan(null); }}>Seguir aquí</button>
      </div>
    </div>
  );
}
