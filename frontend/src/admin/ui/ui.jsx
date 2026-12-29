import { createContext, useCallback, useContext, useEffect, useRef, useState } from "react";
import { ESTADOS } from "../api";

/* Piezas comunes del panel: estados, avisos, ventanas, carga de datos. */

export function Chip({ estado, texto, clase }) {
  const [t, c] = ESTADOS[estado] || [texto || estado, clase || ""];
  return <span className={"chip " + (clase ?? c)}>{texto || t}</span>;
}

export function Cargando({ filas = 3 }) {
  return <div className="cargando" aria-busy="true">{Array.from({ length: filas }, (_, i) => <i key={i} />)}</div>;
}

export function Vacio({ titulo, children }) {
  return <div className="vacio"><b>{titulo}</b>{children}</div>;
}

export function Msj({ tipo = "info", titulo, children }) {
  if (!titulo && !children) return null;
  return <div className={"msj " + tipo} role={tipo === "mal" ? "alert" : "status"}>{titulo && <b>{titulo}</b>}{children}</div>;
}

const Cruz = () => <svg viewBox="0 0 24 24"><path d="M6 6l12 12M18 6 6 18" /></svg>;

/** Panel que entra por la derecha con el detalle de algo. */
export function Lateral({ titulo, alCerrar, pie, children }) {
  useEffect(() => {
    const k = (e) => { if (e.key === "Escape") alCerrar(); };
    window.addEventListener("keydown", k);
    return () => window.removeEventListener("keydown", k);
  }, [alCerrar]);
  return (
    <div className="velo-adm" onMouseDown={(e) => { if (e.target === e.currentTarget) alCerrar(); }}>
      <aside className="lateral" role="dialog" aria-modal="true" aria-label={titulo}>
        <div className="cab"><h2>{titulo}</h2><button className="x" onClick={alCerrar} aria-label="Cerrar"><Cruz /></button></div>
        <div className="cuerpo">{children}</div>
        {pie && <div className="pie">{pie}</div>}
      </aside>
    </div>
  );
}

/** Ventana de confirmación. */
export function Confirmar({ titulo, texto, etiqueta = "Continuar", peligro, alAceptar, alCerrar, children }) {
  return (
    <div className="velo-adm centro" onMouseDown={(e) => { if (e.target === e.currentTarget) alCerrar(); }}>
      <div className="dialogo" role="alertdialog" aria-modal="true" aria-label={titulo}>
        <h2>{titulo}</h2>
        {texto && <p>{texto}</p>}
        {children}
        <div className="pie">
          <button className="b" onClick={alCerrar}>Cancelar</button>
          <button className={"b " + (peligro ? "peligro" : "azul")} onClick={alAceptar}>{etiqueta}</button>
        </div>
      </div>
    </div>
  );
}

const AvisosContext = createContext(() => {});

export function AvisosProvider({ children }) {
  const [lista, setLista] = useState([]);
  const avisar = useCallback((texto, tipo = "info") => {
    const id = Math.random();
    setLista((l) => [...l.slice(-3), { id, texto, tipo }]);
    setTimeout(() => setLista((l) => l.filter((a) => a.id !== id)), tipo === "mal" ? 6500 : 3800);
  }, []);
  return (
    <AvisosContext.Provider value={avisar}>
      {children}
      <div className="avisos-adm" aria-live="polite">
        {lista.map((a) => <div key={a.id} className={"aviso-adm " + a.tipo}>{a.texto}</div>)}
      </div>
    </AvisosContext.Provider>
  );
}

// eslint-disable-next-line react-refresh/only-export-components
export const useAvisos = () => useContext(AvisosContext);

/** Carga datos con estado de carga y error, y permite recargar. */
// eslint-disable-next-line react-refresh/only-export-components
export function useDatos(cargar, deps = []) {
  const [estado, setEstado] = useState({ datos: null, error: "", cargando: true });
  const vivo = useRef(true);
  const fn = useRef(cargar);
  fn.current = cargar;
  const recargar = useCallback(() => {
    setEstado((e) => ({ ...e, cargando: true }));
    return Promise.resolve(fn.current())
      .then((datos) => { if (vivo.current) setEstado({ datos, error: "", cargando: false }); return datos; })
      .catch((e) => { if (vivo.current) setEstado({ datos: null, error: e?.response?.data?.mensaje || e.message || "No se pudo cargar", cargando: false }); });
  }, []);
  useEffect(() => {
    vivo.current = true;
    recargar();
    return () => { vivo.current = false; };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, deps);
  return { ...estado, recargar, setDatos: (d) => setEstado((e) => ({ ...e, datos: typeof d === "function" ? d(e.datos) : d })) };
}

export const pesos = (n) => "$" + Math.round(Number(n) || 0).toLocaleString("es-CO");
export const fecha = (v) => { if (!v) return ""; const d = new Date(v); return Number.isNaN(d.getTime()) ? "" : d.toLocaleString("es-CO", { day: "numeric", month: "short", hour: "2-digit", minute: "2-digit" }); };
