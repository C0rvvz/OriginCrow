/* Departamentos de Colombia (y Bogotá D.C.) para las direcciones de envío. */
export const DEPARTAMENTOS = [
  "Amazonas", "Antioquia", "Arauca", "Atlántico", "Bogotá D.C.", "Bolívar", "Boyacá", "Caldas", "Caquetá",
  "Casanare", "Cauca", "Cesar", "Chocó", "Córdoba", "Cundinamarca", "Guainía", "Guaviare", "Huila",
  "La Guajira", "Magdalena", "Meta", "Nariño", "Norte de Santander", "Putumayo", "Quindío", "Risaralda",
  "San Andrés y Providencia", "Santander", "Sucre", "Tolima", "Valle del Cauca", "Vaupés", "Vichada",
];

/* Ciudades y municipios principales de cada departamento para el desplegable de envío: capitales, áreas
   metropolitanas y ciudades grandes. Si alguien vive en otro municipio, elige "Otra" y lo escribe. [ciudad, departamento] */
export const CIUDADES = [
  ["Leticia", "Amazonas"],
  ["Medellín", "Antioquia"], ["Bello", "Antioquia"], ["Itagüí", "Antioquia"], ["Envigado", "Antioquia"], ["Sabaneta", "Antioquia"], ["La Estrella", "Antioquia"], ["Caldas", "Antioquia"], ["Copacabana", "Antioquia"], ["Girardota", "Antioquia"], ["Barbosa", "Antioquia"], ["Rionegro", "Antioquia"], ["Marinilla", "Antioquia"], ["La Ceja", "Antioquia"], ["El Retiro", "Antioquia"], ["Guarne", "Antioquia"], ["Apartadó", "Antioquia"], ["Turbo", "Antioquia"], ["Caucasia", "Antioquia"], ["Santa Fe de Antioquia", "Antioquia"],
  ["Arauca", "Arauca"],
  ["Barranquilla", "Atlántico"], ["Soledad", "Atlántico"], ["Malambo", "Atlántico"], ["Puerto Colombia", "Atlántico"], ["Sabanalarga", "Atlántico"],
  ["Bogotá", "Bogotá D.C."],
  ["Cartagena", "Bolívar"], ["Magangué", "Bolívar"], ["Turbaco", "Bolívar"],
  ["Tunja", "Boyacá"], ["Duitama", "Boyacá"], ["Sogamoso", "Boyacá"], ["Chiquinquirá", "Boyacá"], ["Paipa", "Boyacá"],
  ["Manizales", "Caldas"], ["Villamaría", "Caldas"], ["La Dorada", "Caldas"],
  ["Florencia", "Caquetá"],
  ["Yopal", "Casanare"],
  ["Popayán", "Cauca"], ["Santander de Quilichao", "Cauca"],
  ["Valledupar", "Cesar"], ["Aguachica", "Cesar"],
  ["Quibdó", "Chocó"],
  ["Montería", "Córdoba"], ["Cereté", "Córdoba"], ["Lorica", "Córdoba"], ["Sahagún", "Córdoba"],
  ["Soacha", "Cundinamarca"], ["Chía", "Cundinamarca"], ["Zipaquirá", "Cundinamarca"], ["Facatativá", "Cundinamarca"], ["Fusagasugá", "Cundinamarca"], ["Girardot", "Cundinamarca"], ["Mosquera", "Cundinamarca"], ["Madrid", "Cundinamarca"], ["Funza", "Cundinamarca"], ["Cajicá", "Cundinamarca"], ["Cota", "Cundinamarca"], ["La Calera", "Cundinamarca"], ["Tocancipá", "Cundinamarca"], ["Sopó", "Cundinamarca"],
  ["Inírida", "Guainía"],
  ["San José del Guaviare", "Guaviare"],
  ["Neiva", "Huila"], ["Pitalito", "Huila"], ["Garzón", "Huila"],
  ["Riohacha", "La Guajira"], ["Maicao", "La Guajira"],
  ["Santa Marta", "Magdalena"], ["Ciénaga", "Magdalena"],
  ["Villavicencio", "Meta"], ["Acacías", "Meta"], ["Granada", "Meta"],
  ["Pasto", "Nariño"], ["Ipiales", "Nariño"], ["Tumaco", "Nariño"],
  ["Cúcuta", "Norte de Santander"], ["Villa del Rosario", "Norte de Santander"], ["Los Patios", "Norte de Santander"], ["Ocaña", "Norte de Santander"], ["Pamplona", "Norte de Santander"],
  ["Mocoa", "Putumayo"], ["Puerto Asís", "Putumayo"],
  ["Armenia", "Quindío"], ["Calarcá", "Quindío"], ["Montenegro", "Quindío"],
  ["Pereira", "Risaralda"], ["Dosquebradas", "Risaralda"], ["Santa Rosa de Cabal", "Risaralda"],
  ["San Andrés", "San Andrés y Providencia"],
  ["Bucaramanga", "Santander"], ["Floridablanca", "Santander"], ["Girón", "Santander"], ["Piedecuesta", "Santander"], ["Barrancabermeja", "Santander"], ["San Gil", "Santander"],
  ["Sincelejo", "Sucre"], ["Corozal", "Sucre"],
  ["Ibagué", "Tolima"], ["Espinal", "Tolima"], ["Melgar", "Tolima"],
  ["Cali", "Valle del Cauca"], ["Palmira", "Valle del Cauca"], ["Jamundí", "Valle del Cauca"], ["Yumbo", "Valle del Cauca"], ["Buenaventura", "Valle del Cauca"], ["Tuluá", "Valle del Cauca"], ["Buga", "Valle del Cauca"], ["Cartago", "Valle del Cauca"], ["Candelaria", "Valle del Cauca"],
  ["Mitú", "Vaupés"],
  ["Puerto Carreño", "Vichada"],
].sort((a, b) => a[0].localeCompare(b[0], "es"));

export const TIPOS_DOCUMENTO = [["CC", "Cédula de ciudadanía"], ["CE", "Cédula de extranjería"], ["TI", "Tarjeta de identidad"], ["PP", "Pasaporte"], ["NIT", "NIT"]];
export const TALLAS_SUPERIOR = ["XS", "S", "M", "L", "XL", "XXL"];
export const TALLAS_INFERIOR = ["28", "30", "32", "34", "36", "38", "40"];
/** Gorras y buckets: talla por medida de la cabeza. [valor, texto] */
export const TALLAS_GORRA = [["S/M", "S/M · 56-57 cm"], ["L/XL", "L/XL · 58-60 cm"]];
// el tipo de gorra va aparte de la talla: una ajustable también puede ser S/M o L/XL
export const AJUSTES_GORRA = [["AJUSTABLE", "Ajustable"], ["CERRADA", "Cerrada (fija)"]];

/** Texto de una dirección guardada en una sola línea (para el pedido). */
export function direccionEnLinea(d) {
  return [d.direccion, d.detalle, d.barrio && "Barrio " + d.barrio].filter(Boolean).join(", ");
}
