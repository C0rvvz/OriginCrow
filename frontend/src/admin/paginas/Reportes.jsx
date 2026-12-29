import { leer, nombreUbicacion } from "../api";
import { Cargando, Chip, Msj, Vacio, pesos, useDatos } from "../ui/ui";

const CANALES = { ONLINE: "Tienda online", TIENDA_FISICA: "Tienda física", VENTA_ONLINE: "Tienda online" };

function Barras({ filas }) {
  const max = Math.max(1, ...filas.map((f) => f.valor));
  return (
    <div className="barras">
      {filas.map((f, i) => (
        <div key={i} className="barra-fila">
          <span>{f.etiqueta}</span>
          <div className="pista"><i style={{ width: (f.valor / max) * 100 + "%" }} /></div>
          <b>{f.texto ?? f.valor}</b>
        </div>
      ))}
    </div>
  );
}

/** Cómo va la marca: ventas, prendas y clientes. */
export default function Reportes() {
  const { datos, cargando, error } = useDatos(async () => {
    const [resumen, canales, estados, clientes, usuarios] = await Promise.all([
      leer("/api/reports/summary"),
      leer("/api/reports/sales-by-channel").catch(() => []),
      leer("/api/reports/garments-by-production-status").catch(() => []),
      leer("/api/reports/customers-general").catch(() => null),
      leer("/api/auth/users").catch(() => []),
    ]);
    return { resumen, canales, estados, clientes, nombres: new Map(usuarios.map((u) => [u.id, u])) };
  });
  const r = datos?.resumen;
  const top = (datos?.clientes?.clientes || []).slice().sort((a, b) => Number(b.valorTotalComprado) - Number(a.valorTotalComprado)).slice(0, 10);

  return (
    <>
      <div className="pag-cab"><div><h1>Reportes</h1><p>Se calculan en el momento con los datos de ventas, producción y QR.</p></div></div>
      {error && <Msj tipo="mal">{error}</Msj>}
      {cargando && !datos && <Cargando />}
      {r && (
        <div className="metricas">
          <div className="metrica"><small>Ventas aprobadas</small><b>{pesos(r.valorTotalVentas)}</b><span className="nota">{r.totalVentas} ventas</span></div>
          <div className="metrica"><small>Prendas vendidas</small><b>{r.prendasVendidas}</b></div>
          <div className="metrica"><small>Disponibles</small><b>{r.prendasDisponibles}</b></div>
          <div className="metrica"><small>En producción</small><b>{r.prendasEnProduccion}</b></div>
          <div className="metrica"><small>QR escaneados</small><b>{r.qrEscaneados}</b></div>
        </div>
      )}
      {datos && (
        <div className="columnas">
          <section className="caja">
            <h2>Ventas por canal</h2>
            {datos.canales.length
              ? <Barras filas={datos.canales.map((c) => ({ etiqueta: CANALES[c.canalVenta] || nombreUbicacion(c.canalVenta), valor: Number(c.valorTotal) || 0, texto: `${pesos(c.valorTotal)} · ${c.ventasAprobadas}` }))} />
              : <p className="nota">Todavía no hay ventas.</p>}
          </section>
          <section className="caja">
            <h2>Prendas por estado de producción</h2>
            {datos.estados.length
              ? <Barras filas={datos.estados.map((e) => ({ etiqueta: <Chip estado={e.estadoProduccion} />, valor: Number(e.cantidadPrendas) || 0 }))} />
              : <p className="nota">Sin prendas registradas.</p>}
          </section>
        </div>
      )}
      {datos && (
        <section style={{ marginTop: 16 }}>
          <h2 style={{ fontSize: 15 }}>Mejores clientes</h2>
          {!top.length ? <Vacio titulo="Sin compras todavía">Cuando alguien pague un pedido aparece aquí.</Vacio> : (
            <div className="tabla-caja">
              <table className="tabla">
                <thead><tr><th>Cliente</th><th>Correo</th><th className="num">Compras</th><th className="num">Total comprado</th></tr></thead>
                <tbody>{top.map((c) => {
                  const u = datos.nombres.get(c.customerId);
                  return <tr key={c.customerId}><td>{u?.nombre || `Cliente ${c.customerId}`}</td><td>{u?.correo || ""}</td><td className="num">{c.comprasAprobadas}</td><td className="num">{pesos(c.valorTotalComprado)}</td></tr>;
                })}</tbody>
              </table>
            </div>
          )}
        </section>
      )}
    </>
  );
}
