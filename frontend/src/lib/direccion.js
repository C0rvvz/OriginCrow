/* Dirección colombiana por partes (Calle 10A Bis Sur # 20B - 30), como la nomenclatura de catastro:
   tipo de vía + número (obligatorios), letra, Bis y cuadrante (opcionales); número de cruce (obligatorio) con
   letra y cuadrante opcionales; y número de placa (obligatorio). Para veredas, fincas o manzanas hay "Otra". */
export const TIPOS_VIA = ["Calle", "Carrera", "Avenida", "Avenida Calle", "Avenida Carrera", "Diagonal", "Transversal", "Circular", "Circunvalar", "Autopista"];
export const LETRAS = ["A", "B", "C", "D", "E", "F", "G", "H"];
export const CUADRANTES = ["Sur", "Este", "Norte", "Oeste"];
export const OTRA = "__otra";
export const VACIA = { tipo: "Calle", num: "", letra: "", bis: false, cuad: "", cruce: "", letraC: "", cuadC: "", placa: "", libre: "" };

const RE = new RegExp(`^(${TIPOS_VIA.join("|")}) (\\d{1,3})([A-H]?)( Bis)?(?: (Sur|Este|Norte|Oeste))? # (\\d{1,3})([A-H]?)(?: (Sur|Este|Norte|Oeste))? - (\\d{1,3})$`);

/** Pasa una dirección escrita a sus partes; si no sigue el formato, queda como "Otra" con el texto tal cual. */
export function partirDireccion(texto) {
  const t = (texto || "").trim();
  if (!t) return { ...VACIA };
  const m = t.match(RE);
  if (!m) return { ...VACIA, tipo: OTRA, libre: t };
  return { tipo: m[1], num: m[2], letra: m[3] || "", bis: !!m[4], cuad: m[5] || "", cruce: m[6], letraC: m[7] || "", cuadC: m[8] || "", placa: m[9], libre: "" };
}

/** Une las partes en el texto de la dirección; vacío mientras falte algo obligatorio. */
export function unirDireccion(p) {
  if (p.tipo === OTRA) return p.libre.trim();
  if (!p.num || !p.cruce || !p.placa) return "";
  return `${p.tipo} ${p.num}${p.letra}${p.bis ? " Bis" : ""}${p.cuad ? " " + p.cuad : ""} # ${p.cruce}${p.letraC}${p.cuadC ? " " + p.cuadC : ""} - ${p.placa}`;
}

