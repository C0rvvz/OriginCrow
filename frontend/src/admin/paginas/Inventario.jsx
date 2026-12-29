import { useMemo, useState } from "react";
import { useSesion } from "../../contexto/SesionContext";
import { crear, leer, mensajeDeError, nombreUbicacion, puede, UBICACIONES } from "../api";
import { Cargando, Chip, Lateral, Msj, Vacio, fecha, useAvisos, useDatos } from "../ui/ui";

const POR_PAGINA = 60;
const DESTINOS = UBICACIONES.filter(([v]) => v !== "CLIENTE" && v !== "PRODUCCION");

function Detalle({ unidad, producto, qr, usuario, alCerrar, alCambio }) {
  const avisar = useAvisos();
  const { datos: historial, recargar } = useDatos(() => leer(`/api/inventory-movements/garment-unit/${unidad.id}`).catch(() => []), [unidad.id]);
  const [destino, setDestino] = useState(unidad.ubicacionActual === "BODEGA" ? "VENTA_ONLINE" : "BODEGA");
  const [disponible, setDisponible] = useState(true);
  const [obs, setObs] = useState("");
  const [error, setError] = useState("");
  const [ocupado, setOcupado] = useState(false);
  const movible = unidad.estadoProduccion === "APROBADA" && ["DISPONIBLE", "NO_DISPONIBLE"].includes(unidad.estadoComercial);

  const mover = async () => {
    setError(""); setOcupado(true);
    try {
      await crear("/api/inventory-movements", {
        garmentUnitId: unidad.id, tipoMovimiento: "TRASLADO", ubicacionOrigen: unidad.ubicacionActual,
        ubicacionDestino: destino, estadoInventario: disponible ? "DISPONIBLE" : "NO_DISPONIBLE", observacion: obs.trim() || null,
      });
      avisar(`Prenda N.º ${unidad.numeroEdicion} movida a ${nombreUbicacion(destino)}`, "ok");
      setObs("");
      await recargar();
      alCambio();
    } catch (e) { setError(mensajeDeError(e)); } finally { setOcupado(false); }
  };

  return (
    <Lateral titulo={`${producto?.nombre || "Prenda"} · N.º ${unidad.numeroEdicion}`} alCerrar={alCerrar}>
      <dl className="dl">
        <dt>Talla</dt><dd>{unidad.talla} · {unidad.color}</dd>
        <dt>Producción</dt><dd><Chip estado={unidad.estadoProduccion} /></dd>
        <dt>Tienda</dt><dd><Chip estado={unidad.estadoComercial} /></dd>
        <dt>Ubicación</dt><dd>{nombreUbicacion(unidad.ubicacionActual)}</dd>
        <dt>QR</dt><dd>{qr?.token || "Sin QR"}</dd>
        <dt>Lote</dt><dd>{unidad.productionBatchId ? `#${unidad.productionBatchId}` : "—"}</dd>
      </dl>
      {movible && puede(usuario, "moverInventario") && (
        <div className="caja">
          <h2>Mover</h2>
          <label className="campo"><span>A dónde</span>
            <select value={destino} onChange={(e) => setDestino(e.target.value)}>
              {DESTINOS.map(([v, t]) => <option key={v} value={v}>{t}</option>)}
            </select>
          </label>
          <label className="check"><input type="checkbox" checked={disponible} onChange={(e) => setDisponible(e.target.checked)} /> Disponible para la venta</label>
          <label className="campo"><span>Nota</span><input value={obs} maxLength="255" onChange={(e) => setObs(e.target.value)} placeholder="Opcional" /></label>
          <button className="b azul" onClick={mover} disabled={ocupado}>Guardar movimiento</button>
          {error && <Msj tipo="mal">{error}</Msj>}
        </div>
      )}
      <h2 style={{ fontSize: 14, margin: "18px 0 8px" }}>Historial</h2>
      {!historial && <Cargando filas={2} />}
      {historial && !historial.length && <p className="nota">Sin movimientos registrados.</p>}
      {historial?.length > 0 && (
        <div className="tabla-caja">
          <table className="tabla">
            <thead><tr><th>Fecha</th><th>Movimiento</th><th>Estado</th></tr></thead>
            <tbody>{[...historial].reverse().map((m) => (
              <tr key={m.id}><td>{fecha(m.fechaMovimiento)}</td><td>{nombreUbicacion(m.ubicacionOrigen) || "—"} a {nombreUbicacion(m.ubicacionDestino)}<br /><small className="nota">{m.observacion}</small></td><td><Chip estado={m.estadoInventario} /></td></tr>
            ))}</tbody>
          </table>
        </div>
      )}
    </Lateral>
  );
}

/** Todas las prendas físicas: dónde está cada una y en qué estado. */
export default function Inventario() {
  const { usuario } = useSesion();
  const [filtro, setFiltro] = useState({ ubicacion: "", comercial: "", producto: "", texto: "" });
  const [pagina, setPagina] = useState(1);
  const [abierta, setAbierta] = useState(null);
  const { datos, cargando, error, recargar } = useDatos(async () => {
    const [unidades, productos, qrs] = await Promise.all([leer("/api/garment-units"), leer("/api/products"), leer("/api/qr-tokens").catch(() => [])]);
    return { unidades, productos: new Map(productos.map((p) => [p.id, p])), qrs: new Map(qrs.map((q) => [q.garmentUnitId, q])) };
  });
  const lista = useMemo(() => {
    if (!datos) return [];
    const t = filtro.texto.trim().toLowerCase();
    return datos.unidades
      .filter((u) => !filtro.ubicacion || u.ubicacionActual === filtro.ubicacion)
      .filter((u) => !filtro.comercial || u.estadoComercial === filtro.comercial)
      .filter((u) => !filtro.producto || String(u.productId) === filtro.producto)
      .filter((u) => !t || `${datos.productos.get(u.productId)?.nombre || ""} ${u.numeroEdicion} ${u.talla} ${datos.qrs.get(u.id)?.token || ""}`.toLowerCase().includes(t))
      .sort((a, b) => a.productId - b.productId || a.numeroEdicion - b.numeroEdicion);
  }, [datos, filtro]);
  const resumen = useMemo(() => {
    const r = { DISPONIBLE: 0, RESERVADA: 0, VENDIDA: 0 };
    (datos?.unidades || []).forEach((u) => { if (u.estadoComercial in r) r[u.estadoComercial]++; });
    return r;
  }, [datos]);
  const cambiarFiltro = (k, v) => { setFiltro((f) => ({ ...f, [k]: v })); setPagina(1); };
  const visibles = lista.slice(0, pagina * POR_PAGINA);

  return (
    <>
      <div className="pag-cab"><div><h1>Inventario</h1><p>Cada fila es una prenda única con su número de edición. Toca una para ver su historial o moverla.</p></div></div>
      {datos && (
        <div className="metricas">
          <div className="metrica"><small>Prendas</small><b>{datos.unidades.length}</b></div>
          <div className="metrica"><small>Disponibles</small><b>{resumen.DISPONIBLE}</b></div>
          <div className="metrica"><small>Apartadas</small><b>{resumen.RESERVADA}</b></div>
          <div className="metrica"><small>Vendidas</small><b>{resumen.VENDIDA}</b></div>
        </div>
      )}
      <div className="filtros">
        <input className="in" type="search" placeholder="Buscar por prenda, número o QR…" value={filtro.texto} onChange={(e) => cambiarFiltro("texto", e.target.value)} aria-label="Buscar" />
        <select className="in" value={filtro.producto} onChange={(e) => cambiarFiltro("producto", e.target.value)} aria-label="Producto">
          <option value="">Todos los productos</option>
          {[...(datos?.productos.values() || [])].map((p) => <option key={p.id} value={p.id}>{p.nombre}</option>)}
        </select>
        <select className="in" value={filtro.ubicacion} onChange={(e) => cambiarFiltro("ubicacion", e.target.value)} aria-label="Ubicación">
          <option value="">Todas las ubicaciones</option>
          {UBICACIONES.map(([v, t]) => <option key={v} value={v}>{t}</option>)}
        </select>
        <select className="in" value={filtro.comercial} onChange={(e) => cambiarFiltro("comercial", e.target.value)} aria-label="Estado en tienda">
          <option value="">Cualquier estado</option>
          {[["DISPONIBLE", "Disponible"], ["NO_DISPONIBLE", "No disponible"], ["RESERVADA", "Apartada"], ["VENDIDA", "Vendida"]].map(([v, t]) => <option key={v} value={v}>{t}</option>)}
        </select>
      </div>
      {error && <Msj tipo="mal">{error}</Msj>}
      {cargando && !datos && <Cargando />}
      {datos && !lista.length && <Vacio titulo="Nada con esos filtros">Prueba con otro filtro o crea un lote en Producción.</Vacio>}
      {lista.length > 0 && (
        <div className="tabla-caja">
          <table className="tabla">
            <thead><tr><th>Prenda</th><th>N.º</th><th>Talla</th><th>Producción</th><th>Tienda</th><th>Ubicación</th></tr></thead>
            <tbody>
              {visibles.map((u) => (
                <tr key={u.id} className="clic" tabIndex={0} onClick={() => setAbierta(u)} onKeyDown={(e) => { if (e.key === "Enter") setAbierta(u); }}>
                  <td>{datos.productos.get(u.productId)?.nombre || `Producto ${u.productId}`}</td><td><b>{u.numeroEdicion}</b></td><td>{u.talla}</td>
                  <td><Chip estado={u.estadoProduccion} /></td><td><Chip estado={u.estadoComercial} /></td><td>{nombreUbicacion(u.ubicacionActual)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {visibles.length < lista.length && <p style={{ textAlign: "center" }}><button className="b" onClick={() => setPagina((p) => p + 1)}>Ver más ({lista.length - visibles.length})</button></p>}
      {abierta && datos && <Detalle unidad={datos.unidades.find((u) => u.id === abierta.id) || abierta} producto={datos.productos.get(abierta.productId)} qr={datos.qrs.get(abierta.id)} usuario={usuario} alCerrar={() => setAbierta(null)} alCambio={recargar} />}
    </>
  );
}
