import { useEffect, useRef, useState } from "react";

/* Botón de accesibilidad: texto más grande, alto contraste, enlaces subrayados, sin animaciones,
 * letra más legible y más espacio entre líneas. Se guarda en el navegador. La X lo esconde;
 * se vuelve a mostrar desde "Accesibilidad" en el pie de página. */
const CLAVE = "oc-accesibilidad";
const OPCIONES = [
  ["contraste", "Alto contraste", "Textos y bordes más oscuros"],
  ["enlaces", "Subrayar enlaces", "Ves qué se puede tocar"],
  ["quieto", "Pausar animaciones", "Nada se mueve solo"],
  ["legible", "Letra más legible", "Una letra más simple"],
  ["espacio", "Más espacio", "Entre líneas y palabras"],
];
const TAMANOS = ["Normal", "Grande", "Más grande", "Muy grande"];

function leer() {
  try { return { texto: 0, oculto: false, ...JSON.parse(localStorage.getItem(CLAVE) || "{}") }; } catch { return { texto: 0, oculto: false }; }
}

const Muneco = () => (
  <svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="12" cy="4" r="2" fill="currentColor" stroke="none" /><path d="M4.5 8.2c2.4.7 4.9 1.1 7.5 1.1s5.1-.4 7.5-1.1M12 9.3v5.2m0 0-3 6.5m3-6.5 3 6.5" /></svg>
);
const Equis = () => <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M6 6l12 12M18 6 6 18" /></svg>;

export default function Accesibilidad() {
  const [conf, setConf] = useState(leer);
  const [abierto, setAbierto] = useState(false);
  const caja = useRef(null);

  useEffect(() => {
    const h = document.documentElement;
    OPCIONES.forEach(([k]) => h.classList.toggle("a11y-" + k, !!conf[k]));
    h.classList.toggle("a11y-texto", conf.texto > 0);
    h.style.setProperty("--a11y-zoom", String(1 + conf.texto * 0.12));
    try { localStorage.setItem(CLAVE, JSON.stringify(conf)); } catch { /* modo privado */ }
  }, [conf]);

  // "Accesibilidad" en el pie vuelve a mostrar el botón y abre el panel
  useEffect(() => {
    const clic = (e) => {
      if (!e.target.closest?.("[data-a11y]")) return;
      e.preventDefault();
      setConf((c) => ({ ...c, oculto: false }));
      setAbierto(true);
    };
    document.addEventListener("click", clic, true);
    return () => document.removeEventListener("click", clic, true);
  }, []);

  useEffect(() => {
    if (!abierto) return undefined;
    const fuera = (e) => { if (caja.current && !caja.current.contains(e.target)) setAbierto(false); };
    const tecla = (e) => { if (e.key === "Escape") setAbierto(false); };
    document.addEventListener("pointerdown", fuera);
    document.addEventListener("keydown", tecla);
    return () => { document.removeEventListener("pointerdown", fuera); document.removeEventListener("keydown", tecla); };
  }, [abierto]);

  if (conf.oculto) return null;
  const cambiar = (k) => setConf((c) => ({ ...c, [k]: !c[k] }));
  const activas = OPCIONES.filter(([k]) => conf[k]).length + (conf.texto ? 1 : 0);

  return (
    <div className={"a11y" + (abierto ? " abierto" : "")} ref={caja}>
      <div className="a11y-pastilla">
        <button className="a11y-abrir" onClick={() => setAbierto((a) => !a)} aria-expanded={abierto} aria-controls="a11yPanel" aria-label="Opciones de accesibilidad" title="Accesibilidad">
          <Muneco />{activas > 0 && <i className="a11y-punto" aria-hidden="true" />}
        </button>
        <span className="a11y-sep" aria-hidden="true" />
        <button className="a11y-esconder" onClick={() => { setAbierto(false); setConf((c) => ({ ...c, oculto: true })); }} aria-label="Esconder el botón de accesibilidad" title="Esconder (vuelve desde el pie de página)">
          <Equis />
        </button>
      </div>
      {abierto && (
        <div className="a11y-panel" id="a11yPanel" role="dialog" aria-label="Accesibilidad">
          <p className="a11y-titulo">Accesibilidad</p>
          <div className="a11y-texto-fila">
            <span>Tamaño del texto <b>{TAMANOS[conf.texto]}</b></span>
            <div>
              <button onClick={() => setConf((c) => ({ ...c, texto: Math.max(0, c.texto - 1) }))} disabled={!conf.texto} aria-label="Texto más pequeño">A-</button>
              <button onClick={() => setConf((c) => ({ ...c, texto: Math.min(3, c.texto + 1) }))} disabled={conf.texto === 3} aria-label="Texto más grande">A+</button>
            </div>
          </div>
          <ul>
            {OPCIONES.map(([k, t, d]) => (
              <li key={k}>
                <button role="switch" aria-checked={!!conf[k]} onClick={() => cambiar(k)}>
                  <span><b>{t}</b><small>{d}</small></span><i aria-hidden="true" />
                </button>
              </li>
            ))}
          </ul>
          <button className="a11y-reset" onClick={() => setConf({ texto: 0, oculto: false })} disabled={!activas}>Restablecer</button>
        </div>
      )}
    </div>
  );
}
