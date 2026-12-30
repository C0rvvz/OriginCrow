/*
 * Cuenta las cargas en curso (peticiones al servidor y secciones que se descargan) para la barra de carga
 * de arriba. Cada carga se cierra una sola vez, aunque se llame dos veces a su función de fin.
 */
let activas = 0;
const oyentes = new Set();
const avisar = () => oyentes.forEach((f) => f(activas));

export function empezarCarga() {
  activas++;
  avisar();
  let fin = false;
  return () => {
    if (fin) return;
    fin = true;
    activas = Math.max(0, activas - 1);
    avisar();
  };
}

export function alCambiarCarga(fn) {
  oyentes.add(fn);
  return () => oyentes.delete(fn);
}

export const cargasActivas = () => activas;
