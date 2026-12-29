/* Desplazamiento suave con la misma curva que la tienda: arranca despacio, acelera y frena suave.
   Se cancela si la persona mueve la rueda, toca la pantalla o usa el teclado. */
let viaje = 0;
const quieto = () => window.matchMedia("(prefers-reduced-motion: reduce)").matches;

export function irSuave(destino, margen = 24) {
  const el = typeof destino === "string" ? document.getElementById(destino) : destino;
  if (!el) return;
  const y0 = window.scrollY;
  const y1 = Math.max(0, el.getBoundingClientRect().top + y0 - margen);
  const d = y1 - y0;
  if (Math.abs(d) < 2) return;
  if (quieto()) { window.scrollTo(0, y1); return; }
  const dur = Math.min(1400, Math.max(600, 400 + Math.sqrt(Math.abs(d)) * 14));
  const t0 = performance.now(), id = ++viaje;
  const curva = (t) => (t < 0.5 ? 8 * t ** 4 : 1 - (-2 * t + 2) ** 4 / 2);
  const eventos = ["wheel", "touchstart", "keydown"];
  const parar = () => { viaje++; quitar(); };
  const quitar = () => eventos.forEach((ev) => window.removeEventListener(ev, parar));
  eventos.forEach((ev) => window.addEventListener(ev, parar, { passive: true, once: true }));
  const paso = (t) => {
    if (id !== viaje) return;
    const k = Math.min(1, (t - t0) / dur);
    window.scrollTo(0, y0 + d * curva(k));
    if (k < 1) requestAnimationFrame(paso); else quitar();
  };
  requestAnimationFrame(paso);
}
