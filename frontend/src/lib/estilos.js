import { useInsertionEffect } from "react";

/* Cada área de la app (tienda, panel, estudio) trae su propia hoja de estilos y la quita al salir,
 * para que las clases de una no choquen con las de la otra. */
const enUso = new Map();

export function useEstilos(id, css) {
  useInsertionEffect(() => {
    let el = document.getElementById(id);
    if (!el) {
      el = document.createElement("style");
      el.id = id;
      el.textContent = css;
      document.head.appendChild(el);
    }
    enUso.set(id, (enUso.get(id) || 0) + 1);
    return () => {
      const n = (enUso.get(id) || 1) - 1;
      enUso.set(id, n);
      if (n <= 0) el.remove();
    };
  }, [id, css]);
}
