import { useMemo, useState } from "react";
import { useSearchParams } from "react-router-dom";
import { cambiar, crear, leer, mensajeDeError } from "../api";
import { Cargando, Chip, Lateral, Msj, Vacio, fecha, pesos, useAvisos, useDatos } from "../ui/ui";

const FILTROS = [["", "Todos"], ["PENDIENTE_PAGO", "Esperando pago"], ["PAGADO", "Por enviar"], ["ENVIADO", "Enviados"], ["ENTREGADO", "Entregados"], ["CANCELADO", "Cancelados"]];

function Detalle({ pedido, alCerrar, alCambio }) {
  const avisar = useAvisos();
  const [guia, setGuia] = useState(pedido.numeroGuia || "");
  const [motivo, setMotivo] = useState("");
  const [error, setError] = useState("");
  const [ocupado, setOcupado] = useState(false);
  const hacer = async (fn, ok) => {
    setError(""); setOcupado(true);
    try { const r = await fn(); avisar(ok, "ok"); alCambio(r); } catch (e) { setError(mensajeDeError(e)); } finally { setOcupado(false); }
  };
  const enviar = () => {
    if (guia.trim().length < 4) { setError("Escribe el número de guía de la transportadora."); return; }
    hacer(() => cambiar(`/api/orders/${pedido.id}/status`, { estado: "ENVIADO", numeroGuia: guia.trim() }), `Pedido #${pedido.id} marcado como enviado`);
  };
  return (
    <Lateral titulo={`Pedido #${pedido.id}`} alCerrar={alCerrar}>
      <p style={{ marginTop: 0 }}><Chip estado={pedido.estado} /> <span className="nota">{fecha(pedido.fechaCreacion)}</span></p>
      <dl className="dl">
        <dt>Recibe</dt><dd>{pedido.nombreDestinatario}</dd>
        <dt>Celular</dt><dd>{pedido.telefono}</dd>
        <dt>Dirección</dt><dd>{pedido.direccionEnvio}, {pedido.ciudad}</dd>
        {pedido.notas && <><dt>Notas</dt><dd>{pedido.notas}</dd></>}
        {pedido.metodoPago && <><dt>Pago</dt><dd>{pedido.metodoPago} {pedido.referenciaPago ? `· ${pedido.referenciaPago}` : ""}</dd></>}
        {pedido.numeroGuia && <><dt>Guía</dt><dd>{pedido.numeroGuia}</dd></>}
        {pedido.motivoCancelacion && <><dt>Motivo</dt><dd>{pedido.motivoCancelacion}</dd></>}
      </dl>
      <div className="tabla-caja" style={{ marginBottom: 14 }}>
        <table className="tabla">
          <thead><tr><th>Prenda</th><th>Talla</th><th>N.º</th><th className="num">Precio</th></tr></thead>
          <tbody>{pedido.items.map((i) => <tr key={i.id}><td>{i.nombreProducto}</td><td>{i.talla}</td><td>{i.numeroEdicion}</td><td className="num">{pesos(i.precioUnitario)}</td></tr>)}</tbody>
        </table>
      </div>
      <dl className="dl">
        <dt>Subtotal</dt><dd>{pesos(pedido.subtotal ?? pedido.total)}</dd>
        {Number(pedido.descuento) > 0 && <><dt>Descuento</dt><dd>−{pesos(pedido.descuento)} ({pedido.cupon})</dd></>}
        <dt>Envío</dt><dd>{Number(pedido.envio) ? pesos(pedido.envio) : "Gratis"}</dd>
        <dt>Total</dt><dd><b>{pesos(pedido.total)}</b></dd>
      </dl>
      {pedido.estado === "PAGADO" && (
        <div className="caja">
          <h2>Despachar</h2>
          <label className="campo"><span>Número de guía</span><input value={guia} maxLength="60" onChange={(e) => setGuia(e.target.value)} placeholder="Ej. 700123456789" /></label>
          <button className="b azul" onClick={enviar} disabled={ocupado}>Marcar como enviado</button>
        </div>
      )}
      {pedido.estado === "ENVIADO" && (
        <div className="caja"><h2>Entrega</h2><p className="nota">Cuando llegue, las prendas quedan entregadas a su dueño.</p>
          <button className="b ok" disabled={ocupado} onClick={() => hacer(() => cambiar(`/api/orders/${pedido.id}/status`, { estado: "ENTREGADO" }), `Pedido #${pedido.id} entregado`)}>Marcar como entregado</button>
        </div>
      )}
      {pedido.estado === "PENDIENTE_PAGO" && (
        <div className="caja"><h2>Cancelar</h2><p className="nota">Libera las prendas para que otra persona las compre.</p>
          <label className="campo"><span>Motivo</span><input value={motivo} maxLength="200" onChange={(e) => setMotivo(e.target.value)} placeholder="Ej. el cliente lo pidió por chat" /></label>
          <button className="b peligro" disabled={ocupado} onClick={() => hacer(() => crear(`/api/orders/${pedido.id}/cancel`, { motivo: motivo.trim() || "Cancelado por el personal" }), `Pedido #${pedido.id} cancelado`)}>Cancelar pedido</button>
        </div>
      )}
      {error && <Msj tipo="mal">{error}</Msj>}
    </Lateral>
  );
}

/** Pedidos de la tienda online: despachar, entregar o cancelar. */
export default function Pedidos() {
  const [params, setParams] = useSearchParams();
  const filtro = params.get("estado") || "";
  const [abierto, setAbierto] = useState(null);
  const [busqueda, setBusqueda] = useState("");
  const { datos, cargando, error, setDatos } = useDatos(() => leer("/api/orders"));
  const lista = useMemo(() => (datos || [])
    .filter((p) => !filtro || p.estado === filtro)
    .filter((p) => !busqueda || `${p.id} ${p.nombreDestinatario} ${p.ciudad} ${p.telefono} ${p.numeroGuia || ""}`.toLowerCase().includes(busqueda.toLowerCase()))
    .sort((a, b) => b.id - a.id), [datos, filtro, busqueda]);
  const cuenta = (e) => (datos || []).filter((p) => !e || p.estado === e).length;

  return (
    <>
      <div className="pag-cab"><div><h1>Pedidos</h1><p>Los pagados esperan despacho. Al marcarlos enviados se guarda la guía; al entregarlos, las prendas quedan a nombre del cliente.</p></div></div>
      <div className="filtros">
        <div className="seg" role="group" aria-label="Estado del pedido">
          {FILTROS.map(([v, t]) => <button key={v} aria-pressed={filtro === v} onClick={() => setParams(v ? { estado: v } : {}, { replace: true })}>{t}<span className="n">{cuenta(v)}</span></button>)}
        </div>
        <input className="in" type="search" placeholder="Buscar por número, nombre, ciudad o guía…" value={busqueda} onChange={(e) => setBusqueda(e.target.value)} aria-label="Buscar pedido" />
      </div>
      {error && <Msj tipo="mal">{error}</Msj>}
      {cargando && !datos && <Cargando />}
      {datos && !lista.length && <Vacio titulo="Sin pedidos aquí">Cuando un cliente compre, aparece en esta lista.</Vacio>}
      {datos && lista.length > 0 && (
        <div className="tabla-caja">
          <table className="tabla">
            <thead><tr><th>#</th><th>Cliente</th><th>Ciudad</th><th>Prendas</th><th className="num">Total</th><th>Estado</th><th>Fecha</th></tr></thead>
            <tbody>
              {lista.map((p) => (
                <tr key={p.id} className="clic" tabIndex={0} onClick={() => setAbierto(p)} onKeyDown={(e) => { if (e.key === "Enter") setAbierto(p); }}>
                  <td><b>{p.id}</b></td><td>{p.nombreDestinatario}</td><td>{p.ciudad}</td><td>{p.items.length}</td>
                  <td className="num">{pesos(p.total)}</td><td><Chip estado={p.estado} /></td><td>{fecha(p.fechaCreacion)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {abierto && <Detalle pedido={abierto} alCerrar={() => setAbierto(null)} alCambio={(r) => { setDatos((l) => l.map((p) => (p.id === r.id ? r : p))); setAbierto(r); }} />}
    </>
  );
}
