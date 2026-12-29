/* Departamentos de Colombia (y Bogotá D.C.) para las direcciones de envío. */
export const DEPARTAMENTOS = [
  "Amazonas", "Antioquia", "Arauca", "Atlántico", "Bogotá D.C.", "Bolívar", "Boyacá", "Caldas", "Caquetá",
  "Casanare", "Cauca", "Cesar", "Chocó", "Córdoba", "Cundinamarca", "Guainía", "Guaviare", "Huila",
  "La Guajira", "Magdalena", "Meta", "Nariño", "Norte de Santander", "Putumayo", "Quindío", "Risaralda",
  "San Andrés y Providencia", "Santander", "Sucre", "Tolima", "Valle del Cauca", "Vaupés", "Vichada",
];

export const TIPOS_DOCUMENTO = [["CC", "Cédula de ciudadanía"], ["CE", "Cédula de extranjería"], ["TI", "Tarjeta de identidad"], ["PP", "Pasaporte"], ["NIT", "NIT"]];
export const TALLAS_SUPERIOR = ["XS", "S", "M", "L", "XL", "XXL"];
export const TALLAS_INFERIOR = ["28", "30", "32", "34", "36", "38", "40"];

/** Texto de una dirección guardada en una sola línea (para el pedido). */
export function direccionEnLinea(d) {
  return [d.direccion, d.detalle, d.barrio && "Barrio " + d.barrio].filter(Boolean).join(", ");
}
