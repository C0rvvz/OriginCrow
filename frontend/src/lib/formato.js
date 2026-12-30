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

/**
 * Referencia del pedido para el cliente: "PED-2026-0014". El número interno es consecutivo entre
 * todos los clientes, así que "#14" se confundía con "llevas 14 pedidos".
 */
export function refPedido(p) {
  if (!p || p.id == null) return "";
  const d = p.fechaCreacion ? new Date(p.fechaCreacion) : new Date();
  const anio = Number.isNaN(d.getTime()) ? new Date().getFullYear() : d.getFullYear();
  return `PED-${anio}-${String(p.id).padStart(4, "0")}`;
}

/** "Pedido de 1 prenda", "Pedido de 3 prendas". */
export const tituloPedido = (p) => {
  const n = p?.items?.length || 0;
  return `Pedido de ${n} ${n === 1 ? "prenda" : "prendas"}`;
};
