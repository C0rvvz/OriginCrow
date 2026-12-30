import { useMemo, useState } from "react";
import { useSearchParams } from "react-router-dom";
import { cambiar, crear, leer, mensajeDeError } from "../api";
import { Cargando, Chip, Lateral, Msj, Vacio, fecha, pesos, useAvisos, useDatos } from "../ui/ui";
import { refPedido } from "../../lib/formato";
import { TRANSPORTADORAS, limpiarGuia, transportadora } from "../../lib/transportadoras";

const FILTROS = [["", "Todos"], ["PENDIENTE_PAGO", "Esperando pago"], ["PAGADO", "Por enviar"], ["ENVIADO", "Enviados"], ["ENTREGADO", "Entregados"], ["CANCELADO", "Cancelados"], ["RECLAMO", "No les llegó"]];
// "No les llegó" no es un estado: son los entregados con un aviso del cliente sin responder
const pasaFiltro = (p, f) => !f || (f === "RECLAMO" ? p.reclamoEstado === "ABIERTO" : p.estado === f);

// pasos del envío que marca el equipo mientras el pedido va en camino (el cliente los ve en su pedido)
const PASOS_ENVIO = [["RECOGIDO", "fechaRecogido", "Recogido por la transportadora"], ["EN_CAMINO", "fechaEnCamino", "En camino"], ["EN_CIUDAD", "fechaEnCiudad", "En la ciudad del cliente"], ["EN_REPARTO", "fechaEnReparto", "En reparto"]];

/** Elegir transportadora y escribir la guía (el mensajero propio no lleva guía). */
function CamposEnvio({ trans, setTrans, guia, setGuia }) {
  const sinGuia = transportadora(trans)?.sinGuia;
  return (
    <>
      <label className="campo"><span>Transportadora</span>
        <select value={trans} onChange={(e) => setTrans(e.target.value)}>
          <option value="">Elige…</option>
          {TRANSPORTADORAS.map((t) => <option key={t.codigo} value={t.codigo}>{t.nombre}</option>)}
        </select>
      </label>
      {!sinGuia && (
        <label className="campo"><span>Número de guía {trans && trans !== "OTRA" ? "" : "(si ya lo tienes)"}</span>
          <input value={guia} maxLength="60" inputMode="text" autoComplete="off" onChange={(e) => setGuia(limpiarGuia(e.target.value))} placeholder="Ej. 700123456789" />
        </label>
      )}
    </>
  );
}

/** Corregir o completar la guía después de despachar: a veces la transportadora la entrega más tarde. */
function GuiaEnvio({ pedido, ocupado, hacer }) {
  const [abierto, setAbierto] = useState(!pedido.transportadora && !pedido.numeroGuia);
  const [trans, setTrans] = useState(pedido.transportadora || "");
  const [guia, setGuia] = useState(pedido.numeroGuia || "");
  const t = transportadora(pedido.transportadora);
  const guardar = () => hacer(() => crear(`/api/orders/${pedido.id}/shipping`, { transportadora: trans, numeroGuia: t?.sinGuia ? "" : guia }), "Guía guardada").then(() => setAbierto(false)).catch(() => {});
  return (
    <div className="caja">
      <h2>Transportadora y guía</h2>
      {!abierto ? (
        <>
          <p className="nota">{t ? t.nombre : "Sin transportadora"}{pedido.numeroGuia ? ` · Guía ${pedido.numeroGuia}` : t?.sinGuia ? "" : " · sin guía todavía"}</p>
          <button className="b" type="button" onClick={() => setAbierto(true)} disabled={ocupado}>Cambiar</button>
        </>
      ) : (
        <>
          <CamposEnvio trans={trans} setTrans={setTrans} guia={guia} setGuia={setGuia} />
          <button className="b azul" type="button" onClick={guardar} disabled={ocupado || !trans}>Guardar</button>
        </>
      )}
    </div>
  );
}

function Seguimiento({ pedido, ocupado, hacer }) {
  const [nota, setNota] = useState("");
  const siguiente = PASOS_ENVIO.find(([, k]) => !pedido[k]);
  return (
    <div className="caja">
      <h2>Seguimiento del envío</h2>
      <ol className="pasos-envio">
        {PASOS_ENVIO.map(([paso, k, nombre]) => (
          <li key={paso} className={pedido[k] ? "hecho" : ""}>
            <span className="marca" aria-hidden="true" />
            <span>{nombre}</span>
            <small>{pedido[k] ? fecha(pedido[k]) : ""}</small>
          </li>
        ))}
      </ol>
      {pedido.notaEnvio && <p className="nota">Última nota: {pedido.notaEnvio}</p>}
      {siguiente && (
        <>
          <label className="campo"><span>Nota para el cliente (opcional)</span><input value={nota} maxLength="200" onChange={(e) => setNota(e.target.value)} placeholder="Ej. Llega mañana en la tarde" /></label>
          <button className="b azul" disabled={ocupado}
            onClick={() => hacer(() => crear(`/api/orders/${pedido.id}/tracking`, { paso: siguiente[0], nota: nota.trim() }), `Marcado: ${siguiente[2].toLowerCase()}`).then(() => setNota("")).catch(() => {})}>
            Marcar «{siguiente[2]}»
          </button>
        </>
      )}
    </div>
  );
}

function Reclamo({ pedido, ocupado, hacer }) {
  const [respuesta, setRespuesta] = useState("");
  if (!pedido.reclamoEstado) return null;
  const abierto = pedido.reclamoEstado === "ABIERTO";
  return (
    <div className={"caja" + (abierto ? " caja-alerta" : "")}>
      <h2>{abierto ? "El cliente dice que no le llegó" : "Aviso de no recibido (resuelto)"}</h2>
      <p className="nota">Avisó el {fecha(pedido.fechaReclamo)}:</p>
      <blockquote className="cita-cliente">{pedido.reclamoMotivo}</blockquote>
      {abierto ? (
        <>
          <label className="campo"><span>Respuesta para el cliente</span>
            <textarea rows="3" value={respuesta} maxLength="500" onChange={(e) => setRespuesta(e.target.value)} placeholder="Ej. Hablamos con la transportadora: lo reenvían mañana con la guía 7001…" />
          </label>
          <button className="b ok" disabled={ocupado || respuesta.trim().length < 5}
            onClick={() => hacer(() => crear(`/api/orders/${pedido.id}/not-received/resolve`, { respuesta: respuesta.trim() }), "Respuesta enviada al cliente").catch(() => {})}>
            Responder y cerrar el aviso
          </button>
        </>
      ) : (
        <p className="nota">Respondiste el {fecha(pedido.fechaReclamoResuelto)}: {pedido.reclamoRespuesta}</p>
      )}
    </div>
  );
}

function Detalle({ pedido, alCerrar, alCambio }) {
  const avisar = useAvisos();
  const [guia, setGuia] = useState(pedido.numeroGuia || "");
  const [trans, setTrans] = useState(pedido.transportadora || "");
  const [motivo, setMotivo] = useState("");
  const [error, setError] = useState("");
  const [ocupado, setOcupado] = useState(false);
  const hacer = async (fn, ok) => {
    setError(""); setOcupado(true);
    try { const r = await fn(); avisar(ok, "ok"); alCambio(r); } catch (e) { setError(mensajeDeError(e)); throw e; } finally { setOcupado(false); }
  };
  const enviar = () => {
    const t = transportadora(trans);
    if (!t) { setError("Elige con qué transportadora sale el pedido."); return; }
    if (!t.sinGuia && t.codigo !== "OTRA" && guia.length < 4) { setError(`Escribe el número de guía de ${t.nombre}.`); return; }
    hacer(() => cambiar(`/api/orders/${pedido.id}/status`, { estado: "ENVIADO", transportadora: t.codigo, numeroGuia: t.sinGuia ? "" : guia }), `Pedido ${refPedido(pedido)} marcado como enviado`).catch(() => {});
  };
  return (
    <Lateral titulo={`Pedido ${refPedido(pedido)}`} alCerrar={alCerrar}>
      <p style={{ marginTop: 0 }}><Chip estado={pedido.estado} /> <span className="nota">{fecha(pedido.fechaCreacion)}</span></p>
      <dl className="dl">
        <dt>Recibe</dt><dd>{pedido.nombreDestinatario}</dd>
        <dt>Celular</dt><dd>{pedido.telefono}</dd>
        <dt>Dirección</dt><dd>{pedido.direccionEnvio}, {pedido.ciudad}</dd>
        {pedido.notas && <><dt>Notas</dt><dd>{pedido.notas}</dd></>}
        {pedido.metodoPago && <><dt>Pago</dt><dd>{pedido.metodoPago} {pedido.referenciaPago ? `· ${pedido.referenciaPago}` : ""}</dd></>}
        {pedido.estado === "CANCELADO" && pedido.numeroGuia && <><dt>Guía</dt><dd>{pedido.numeroGuia}</dd></>}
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
          <CamposEnvio trans={trans} setTrans={setTrans} guia={guia} setGuia={setGuia} />
          <button className="b azul" onClick={enviar} disabled={ocupado}>Marcar como enviado</button>
        </div>
      )}
      {(pedido.estado === "ENVIADO" || pedido.estado === "ENTREGADO") && <GuiaEnvio pedido={pedido} ocupado={ocupado} hacer={hacer} />}
      {pedido.estado === "ENVIADO" && <Seguimiento pedido={pedido} ocupado={ocupado} hacer={hacer} />}
      {pedido.estado === "ENTREGADO" && <Reclamo pedido={pedido} ocupado={ocupado} hacer={hacer} />}
      {pedido.estado === "ENVIADO" && (
        <div className="caja"><h2>Entrega</h2><p className="nota">Cuando llegue, las prendas quedan entregadas a su dueño.</p>
          <button className="b ok" disabled={ocupado} onClick={() => hacer(() => cambiar(`/api/orders/${pedido.id}/status`, { estado: "ENTREGADO" }), `Pedido ${refPedido(pedido)} entregado`).catch(() => {})}>Marcar como entregado</button>
        </div>
      )}
      {pedido.estado === "PENDIENTE_PAGO" && (
        <div className="caja"><h2>Cancelar</h2><p className="nota">Libera las prendas para que otra persona las compre.</p>
          <label className="campo"><span>Motivo</span><input value={motivo} maxLength="200" onChange={(e) => setMotivo(e.target.value)} placeholder="Ej. el cliente lo pidió por chat" /></label>
          <button className="b peligro" disabled={ocupado} onClick={() => hacer(() => crear(`/api/orders/${pedido.id}/cancel`, { motivo: motivo.trim() || "Cancelado por el personal" }), `Pedido ${refPedido(pedido)} cancelado`).catch(() => {})}>Cancelar pedido</button>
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
    .filter((p) => pasaFiltro(p, filtro))
    .filter((p) => !busqueda || `${p.id} ${refPedido(p)} ${p.nombreDestinatario} ${p.ciudad} ${p.telefono} ${p.numeroGuia || ""}`.toLowerCase().includes(busqueda.toLowerCase()))
    .sort((a, b) => b.id - a.id), [datos, filtro, busqueda]);
  const cuenta = (e) => (datos || []).filter((p) => pasaFiltro(p, e)).length;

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
            <thead><tr><th>Referencia</th><th>Cliente</th><th>Ciudad</th><th>Prendas</th><th className="num">Total</th><th>Estado</th><th>Fecha</th></tr></thead>
            <tbody>
              {lista.map((p) => (
                <tr key={p.id} className="clic" tabIndex={0} onClick={() => setAbierto(p)} onKeyDown={(e) => { if (e.key === "Enter") setAbierto(p); }}>
                  <td><b translate="no">{refPedido(p)}</b></td><td>{p.nombreDestinatario}</td><td>{p.ciudad}</td><td>{p.items.length}</td>
                  <td className="num">{pesos(p.total)}</td><td><Chip estado={p.estado} />{p.reclamoEstado === "ABIERTO" && <> <Chip texto="No le llegó" clase="mal" /></>}</td><td>{fecha(p.fechaCreacion)}</td>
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
