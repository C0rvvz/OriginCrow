export const pesos = (n) => "$" + Math.round(Number(n) || 0).toLocaleString("es-CO");

export function fechaCorta(valor) {
  if (!valor) return "";
  const d = new Date(valor);
  if (Number.isNaN(d.getTime())) return "";
  return d.toLocaleDateString("es-CO", { day: "numeric", month: "short", year: "numeric" });
}

export function fechaHora(valor) {
  if (!valor) return "";
  const d = new Date(valor);
  if (Number.isNaN(d.getTime())) return "";
  return d.toLocaleString("es-CO", { day: "numeric", month: "short", hour: "2-digit", minute: "2-digit" });
}

export const ESTADOS_PEDIDO = {
  PENDIENTE_PAGO: { texto: "Pendiente de pago", clase: "aviso" },
  PAGADO: { texto: "Pagado", clase: "ok" },
  ENVIADO: { texto: "Enviado", clase: "info" },
  ENTREGADO: { texto: "Entregado", clase: "ok" },
  CANCELADO: { texto: "Cancelado", clase: "mal" },
};

export const METODOS_PAGO = [
  ["NEQUI", "Nequi"],
  ["PSE", "PSE"],
  ["TARJETA", "Tarjeta"],
  ["DAVIPLATA", "Daviplata"],
];
