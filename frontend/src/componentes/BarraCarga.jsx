import { useEffect, useRef, useState } from "react";
import { useLocation } from "react-router-dom";
import { alCambiarCarga, cargasActivas, empezarCarga } from "../lib/cargando";

/**
 * Barra dorada arriba de la pantalla mientras la página espera al servidor o cambia de sección.
 * Aparece solo si la espera pasa de 150 ms (así no parpadea en lo rápido), avanza sola hasta ~90 %
 * y se completa cuando termina todo.
 */
// sus propios estilos: la barra se ve igual en la tienda y en el panel (cada área carga su CSS aparte)
const CSS = `.barra-carga{position:fixed;top:0;left:0;right:0;height:3px;z-index:9999;pointer-events:none;opacity:0;transition:opacity .3s ease .15s}
.barra-carga.ver{opacity:1;transition-delay:0s}
.barra-carga i{display:block;height:100%;background:linear-gradient(90deg,#6e1526,#c6a25c,#e4cb93);box-shadow:0 0 10px rgba(198,162,92,.6);transform-origin:0 50%;transition:transform .25s ease}
@media(prefers-reduced-motion:reduce){.barra-carga i{transition:none}}`;

export default function BarraCarga() {
  const [avance, setAvance] = useState(0);
  const [visible, setVisible] = useState(false);
  const t = useRef({});
  const { pathname } = useLocation();

  // al cambiar de página, un pulso corto para que se note que algo pasó
  useEffect(() => {
    const fin = empezarCarga();
    const id = setTimeout(fin, 350);
    return () => { clearTimeout(id); fin(); };
  }, [pathname]);

  useEffect(() => {
    const r = t.current;
    const actualizar = (n) => {
      clearTimeout(r.mostrar); clearTimeout(r.ocultar); clearInterval(r.goteo);
      if (n > 0) {
        r.mostrar = setTimeout(() => {
          setVisible(true);
          setAvance((a) => (a > 0 && a < 90 ? a : 12));
          r.goteo = setInterval(() => setAvance((a) => (a < 90 ? a + (90 - a) * 0.12 : a)), 250);
        }, 150);
      } else {
        setAvance((a) => (a > 0 ? 100 : 0));
        r.ocultar = setTimeout(() => { setVisible(false); setAvance(0); }, 450);
      }
    };
    const quitar = alCambiarCarga(actualizar);
    actualizar(cargasActivas());
    return () => { quitar(); clearTimeout(r.mostrar); clearTimeout(r.ocultar); clearInterval(r.goteo); };
  }, []);

  return (
    <>
    <style>{CSS}</style>
    <div className={"barra-carga" + (visible ? " ver" : "")} role="progressbar" aria-label="Cargando"
      aria-valuemin="0" aria-valuemax="100" aria-valuenow={Math.round(avance)} aria-hidden={!visible}>
      <i style={{ transform: `scaleX(${avance / 100})` }} />
    </div>
    </>
  );
}
