/* Dirección colombiana por partes (Calle 10A Bis Sur # 20B - 30), como la nomenclatura de catastro:
   tipo de vía + número (obligatorios), letra, Bis y cuadrante (opcionales); número de cruce (obligatorio) con
   letra y cuadrante opcionales; y número de placa (obligatorio). Para veredas, fincas o manzanas hay "Otra". */
export const TIPOS_VIA = ["Calle", "Carrera", "Avenida", "Avenida Calle", "Avenida Carrera", "Diagonal", "Transversal", "Circular", "Circunvalar", "Autopista"];
export const LETRAS = ["A", "B", "C", "D", "E", "F", "G", "H"];
export const CUADRANTES = ["Sur", "Este", "Norte", "Oeste"];
export const OTRA = "__otra";
export const VACIA = { tipo: "Calle", num: "", letra: "", bis: false, cuad: "", cruce: "", letraC: "", cuadC: "", placa: "", extra: "", libre: "" };

// cómo la escribe la gente: con abreviaturas (Cl, Cra, Kr, Av, Dg, Tv…), en minúsculas, con "No." en vez de #
const ALIAS = [
  ["Avenida Calle", "avenida calle|av\\.? calle|ac"],
  ["Avenida Carrera", "avenida carrera|av\\.? carrera|ak"],
  ["Avenida", "avenida|av"],
  ["Calle", "calle|clle|cll|cl"],
  ["Carrera", "carrera|carr|cra|kra|kr|cr"],
  ["Diagonal", "diagonal|diag|dg"],
  ["Transversal", "transversal|transv|trans|tv|tr"],
  ["Circular", "circular|cir"],
  ["Circunvalar", "circunvalar|circ"],
  ["Autopista", "autopista|aut"],
];
const CUAD = "sur|este|norte|oeste";
const RE = new RegExp(
  `^(${ALIAS.map(([, a]) => a).join("|")})\\.?\\s+(\\d{1,3})\\s*([a-h])?\\s*(bis)?\\s*(${CUAD})?\\s*`
  + `(?:#|no\\.?|n[°º]|n[uú]mero)\\s*(\\d{1,3})\\s*([a-h])?\\s*(${CUAD})?\\s*[-–]\\s*(\\d{1,3})`
  + `(?:\\s*[,;]?\\s+(.+)|\\s*[,;]\\s*(.+))?$`,
  "i",
);
const tipoDe = (txt) => (ALIAS.find(([, a]) => new RegExp(`^(${a})$`, "i").test(txt.replace(/\\.$/, ""))) || ["Calle"])[0];
const nombre = (c) => (c ? c[0].toUpperCase() + c.slice(1).toLowerCase() : "");

/**
 * Pasa una dirección escrita a sus partes. Lo que va después de la placa (", Apto 301, Barrio Laureles")
 * queda en "extra" para no perderlo. Si no sigue el formato, queda como "Otra" con el texto tal cual.
 */
export function partirDireccion(texto) {
  const t = (texto || "").trim().replace(/\\s+/g, " ");
  if (!t) return { ...VACIA };
  const m = t.match(RE);
  if (!m) return { ...VACIA, tipo: OTRA, libre: t };
  return {
    tipo: tipoDe(m[1]), num: m[2], letra: (m[3] || "").toUpperCase(), bis: !!m[4], cuad: nombre(m[5]),
    cruce: m[6], letraC: (m[7] || "").toUpperCase(), cuadC: nombre(m[8]), placa: m[9],
    extra: (m[10] || m[11] || "").trim(), libre: "",
  };
}

/** Une las partes en el texto de la dirección; vacío mientras falte algo obligatorio. */
export function unirDireccion(p) {
  if (p.tipo === OTRA) return p.libre.trim();
  if (!p.num || !p.cruce || !p.placa) return "";
  const base = `${p.tipo} ${p.num}${p.letra}${p.bis ? " Bis" : ""}${p.cuad ? " " + p.cuad : ""} # ${p.cruce}${p.letraC}${p.cuadC ? " " + p.cuadC : ""} - ${p.placa}`;
  const extra = (p.extra || "").trim();
  return extra ? `${base}, ${extra}` : base;
}

