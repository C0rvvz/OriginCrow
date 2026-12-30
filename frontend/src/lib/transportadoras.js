// Transportadoras con las que se despacha. La página de rastreo es la oficial de cada empresa;
// allí el cliente pega su número de guía (ninguna acepta la guía por enlace de forma estable).
// Si una empresa cambia su página, basta con actualizar la URL aquí.
export const TRANSPORTADORAS = [
  { codigo: "SERVIENTREGA", nombre: "Servientrega", rastreo: "https://www.servientrega.com/wps/portal/rastreo-envio" },
  { codigo: "INTERRAPIDISIMO", nombre: "Interrapidísimo", rastreo: "https://interrapidisimo.com/sigue-tu-envio/" },
  { codigo: "COORDINADORA", nombre: "Coordinadora", rastreo: "https://www.coordinadora.com/" },
  { codigo: "ENVIA", nombre: "Envía", rastreo: "https://envia.co/" },
  { codigo: "TCC", nombre: "TCC", rastreo: "https://tcc.com.co/" },
  { codigo: "DEPRISA", nombre: "Deprisa", rastreo: "https://www.deprisa.com/" },
  { codigo: "472", nombre: "4-72", rastreo: "https://www.4-72.com.co/" },
  { codigo: "PROPIO", nombre: "Mensajero de Origin Crow", rastreo: null, sinGuia: true },
  { codigo: "OTRA", nombre: "Otra transportadora", rastreo: null },
];

export const transportadora = (codigo) => TRANSPORTADORAS.find((t) => t.codigo === codigo) || null;

/** Solo letras, números y guiones, como lo valida el servidor. */
export const limpiarGuia = (texto) => (texto || "").toUpperCase().replace(/[^A-Z0-9-]/g, "").slice(0, 60);
