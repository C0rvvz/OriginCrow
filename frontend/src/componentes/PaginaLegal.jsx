import { useEffect } from "react";
import { useLocation } from "react-router-dom";
import Marco from "./Marco";
import { irSuave } from "../lib/desplazar";
import { falta } from "../lib/empresa";

/** Un dato de la empresa; si todavía no está lleno, se ve marcado para que no pase desapercibido. */
export function Dato({ v }) {
  return falta(v) ? <span className="legal-falta">por definir</span> : <>{v}</>;
}

/** Página legal: título, índice a la izquierda y secciones numeradas. */
/** El índice baja suave a cada sección y deja la dirección con su #, para compartirla. */
function irA(ev, id) {
  ev.preventDefault();
  irSuave(id);
  try { window.history.replaceState(window.history.state, "", "#" + id); } catch { /* nada */ }
}

export default function PaginaLegal({ titulo, bajada, secciones }) {
  const { hash } = useLocation();
  // si llegas con #seccion (por ejemplo desde el pie de la tienda), la página baja suave hasta esa sección
  useEffect(() => {
    if (!hash) return undefined;
    const t = setTimeout(() => irSuave(decodeURIComponent(hash.slice(1))), 350);
    return () => clearTimeout(t);
  }, [hash]);
  return (
    <Marco>
      <article className="legal-pag wrap">
        <div className="legal-cab">
          <p className="sobre">LEGAL</p>
          <h1 className="titulo">{titulo}</h1>
          <p className="bajada">{bajada}</p>
        </div>
        <div className="legal-cuerpo">
          <nav className="legal-indice" aria-label="Contenido">
            <p>CONTENIDO</p>
            <ol>{secciones.map((s) => <li key={s.id}><a href={"#" + s.id} onClick={(ev) => irA(ev, s.id)}>{s.titulo}</a></li>)}</ol>
          </nav>
          <div className="legal-texto">
            {secciones.map((s, i) => (
              <section id={s.id} key={s.id}>
                <h2>{i + 1}. {s.titulo}</h2>
                {s.contenido}
              </section>
            ))}
          </div>
        </div>
      </article>
    </Marco>
  );
}
