import { useMemo, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { useSesion } from "../../contexto/SesionContext";
import { crear, cambiar, enLote, leer, mensajeDeError, nombreUbicacion, puede } from "../api";
import { Cargando, Chip, Confirmar, Lateral, Msj, Vacio, fecha, useAvisos, useDatos } from "../ui/ui";
import { fotoDe, rutaFoto, FOTO_ESPERA } from "../../api/tienda";

const JUEGOS_TALLAS = { ropa: ["S", "M", "L", "XL", "XXL"], unica: ["Única"], gorras: ["S/M", "L/XL"] };
const PUNTOS = [["tallaCorrecta", "Talla"], ["colorCorrecto", "Color"], ["disenoCorrecto", "Diseño"], ["estampadoCorrecto", "Estampado"], ["acabadoCorrecto", "Acabado"], ["qrFunciona", "QR"]];
const TODO_BIEN = Object.fromEntries(PUNTOS.map(([k]) => [k, true]));

/** En qué parte del proceso va cada prenda del lote. */
function contar(unidades, pasos, qrs) {
  const c = { total: unidades.length, sinIniciar: [], enProduccion: [], enCalidad: [], aprobadas: [], rechazadas: [], sinQr: [], porPublicar: [], publicadas: [] };
  for (const u of unidades) {
    const ps = pasos.get(u.id) || [];
    const pendientes = ps.some((p) => p.estado !== "COMPLETADO");
    if (u.estadoProduccion === "CREADA" && !ps.length) c.sinIniciar.push(u);
    else if (u.estadoProduccion === "CREADA" || u.estadoProduccion === "EN_PRODUCCION" || (u.estadoProduccion === "RECHAZADA" && pendientes)) c.enProduccion.push(u);
    else if (u.estadoProduccion === "EN_CALIDAD") c.enCalidad.push(u);
    else if (u.estadoProduccion === "RECHAZADA") c.rechazadas.push(u);
    else if (u.estadoProduccion === "APROBADA") {
      c.aprobadas.push(u);
      if (!qrs.has(u.id)) c.sinQr.push(u);
      else if (u.estadoComercial === "NO_DISPONIBLE") c.porPublicar.push(u);
      else c.publicadas.push(u);
    }
  }
  return c;
}

function NuevoLote({ productos, usuario, alCerrar, alCrear }) {
  const avisar = useAvisos();
  const activos = productos.filter((p) => p.estado === "ACTIVO");
  const [productId, setProductId] = useState(activos[0]?.id || "");
  const producto = activos.find((p) => String(p.id) === String(productId));
  const juegoInicial = producto?.categoria === "Headwear" ? "gorras" : "ropa";
  const [juego, setJuego] = useState(juegoInicial);
  const [cant, setCant] = useState({ S: 4, M: 8, L: 8, XL: 4, XXL: 0, "Única": 10, "S/M": 5, "L/XL": 5 });
  const [color, setColor] = useState("");
  const [obs, setObs] = useState("");
  const [error, setError] = useState("");
  const [enviando, setEnviando] = useState(false);
  const tallas = JUEGOS_TALLAS[juego];
  const total = tallas.reduce((s, t) => s + Math.max(0, Number(cant[t]) || 0), 0);

  const guardar = async () => {
    setError("");
    if (!producto) { setError("Elige un producto activo."); return; }
    if (!total) { setError("Agrega al menos una prenda."); return; }
    setEnviando(true);
    try {
      const r = await crear("/api/production-batches", {
        productId: producto.id, collectionId: producto.collectionId, designId: producto.designId,
        responsable: usuario.nombre, observaciones: obs.trim() || null,
        items: tallas.filter((t) => Number(cant[t]) > 0).map((t) => ({ talla: t, color: color.trim() || producto.designNombre?.replace(/^Diseño /, "") || "Negro", cantidad: Number(cant[t]) })),
      });
      avisar(`Lote #${r.id} creado con ${r.cantidadTotal} prendas numeradas`, "ok");
      alCrear(r);
    } catch (e) {
      setError(mensajeDeError(e));
    } finally {
      setEnviando(false);
    }
  };

  return (
    <Lateral titulo="Nuevo lote de producción" alCerrar={alCerrar} pie={<><button className="b" onClick={alCerrar}>Cancelar</button><button className="b azul" onClick={guardar} disabled={enviando || !total} aria-busy={enviando}>{enviando ? "Creando…" : `Crear lote · ${total} prendas`}</button></>}>
      {!activos.length && <Msj tipo="aviso" titulo="No hay productos activos">Crea un producto desde un diseño aprobado.</Msj>}
      <label className="campo"><span>Producto</span>
        <select value={productId} onChange={(e) => { setProductId(e.target.value); const p = activos.find((x) => String(x.id) === e.target.value); setJuego(p?.categoria === "Headwear" ? "gorras" : "ropa"); }}>
          {activos.map((p) => <option key={p.id} value={p.id}>{p.nombre} · {p.collectionNombre}</option>)}
        </select>
      </label>
      <div className="campo"><span>Tallas</span>
        <div className="seg" role="group" aria-label="Tipo de tallas">
          {[["ropa", "S a XXL"], ["gorras", "S/M y L/XL"], ["unica", "Única"]].map(([v, t]) => <button key={v} aria-pressed={juego === v} onClick={() => setJuego(v)}>{t}</button>)}
        </div>
      </div>
      <div className="tallas-in">
        {tallas.map((t) => (
          <label key={t}>{t}<input className="in" type="number" min="0" max="500" inputMode="numeric" value={cant[t]} onChange={(e) => setCant({ ...cant, [t]: e.target.value })} /></label>
        ))}
      </div>
      <label className="campo"><span>Color</span><input value={color} maxLength="40" onChange={(e) => setColor(e.target.value)} placeholder="Negro" /></label>
      <label className="campo"><span>Observaciones</span><textarea rows="2" maxLength="255" value={obs} onChange={(e) => setObs(e.target.value)} placeholder="Tela, taller, fecha de entrega…" /></label>
      <p className="nota">Cada prenda recibe su número de edición dentro de la colección. Si el producto o la colección no tienen cupo, el lote no se crea.</p>
      {error && <Msj tipo="mal">{error}</Msj>}
    </Lateral>
  );
}

function Rechazar({ unidad, alCerrar, alHecho }) {
  const [puntos, setPuntos] = useState({ ...TODO_BIEN });
  const [obs, setObs] = useState("");
  const [error, setError] = useState("");
  const enviar = async () => {
    if (Object.values(puntos).every(Boolean)) { setError("Marca al menos un punto que falló."); return; }
    if (obs.trim().length < 3) { setError("Escribe qué falló."); return; }
    try {
      await crear("/api/quality-reviews", { garmentUnitId: unidad.id, ...puntos, observacion: obs.trim() });
      alHecho();
    } catch (e) { setError(mensajeDeError(e)); }
  };
  return (
    <Confirmar titulo={`Rechazar la prenda N.º ${unidad.numeroEdicion}`} etiqueta="Rechazar" peligro alCerrar={alCerrar} alAceptar={enviar}>
      <p className="nota">Desmarca lo que no pasó el control:</p>
      {PUNTOS.map(([k, t]) => <label key={k} className="check"><input type="checkbox" checked={puntos[k]} onChange={(e) => setPuntos({ ...puntos, [k]: e.target.checked })} /> {t} correcto</label>)}
      <label className="campo"><span>Qué falló</span><textarea rows="2" value={obs} maxLength="1000" onChange={(e) => setObs(e.target.value)} /></label>
      {error && <Msj tipo="mal">{error}</Msj>}
    </Confirmar>
  );
}

function DetalleLote({ lote, unidades, pasos, qrs, usuario, alCerrar, alCambio }) {
  const avisar = useAvisos();
  const [rechazar, setRechazar] = useState(null);
  const orden = [...unidades].sort((a, b) => a.numeroEdicion - b.numeroEdicion);
  const reprocesar = async (u) => {
    try {
      const p = await crear("/api/production-steps", { garmentUnitId: u.id, nombrePaso: `REPROCESO_${Date.now()}`, observacion: "Reproceso tras control de calidad", responsableId: usuario.id });
      await cambiar(`/api/production-steps/${p.id}/complete`, { observacion: "Listo", responsableId: usuario.id });
      await crear(`/api/production-steps/garment-unit/${u.id}/finish`);
      avisar(`Prenda N.º ${u.numeroEdicion} volvió a calidad`, "ok");
      alCambio();
    } catch (e) { avisar(mensajeDeError(e), "mal"); }
  };
  return (
    <Lateral titulo={`Lote #${lote.id} · ${unidades.length} prendas`} alCerrar={alCerrar}>
      <div className="tabla-caja">
        <table className="tabla">
          <thead><tr><th>N.º</th><th>Talla</th><th>Producción</th><th>Tienda</th><th>QR</th><th></th></tr></thead>
          <tbody>
            {orden.map((u) => (
              <tr key={u.id}>
                <td><b>{u.numeroEdicion}</b></td>
                <td>{u.talla}</td>
                <td><Chip estado={u.estadoProduccion} />{(pasos.get(u.id) || []).length > 0 && u.estadoProduccion === "CREADA" && <><br /><small className="nota">en confección</small></>}</td>
                <td><Chip estado={u.estadoComercial} /><br /><small className="nota">{nombreUbicacion(u.ubicacionActual)}</small></td>
                <td><small>{qrs.get(u.id)?.token || "—"}</small></td>
                <td>
                  {u.estadoProduccion === "EN_CALIDAD" && puede(usuario, "calidad") && <button className="b peligro chico" onClick={() => setRechazar(u)}>Rechazar</button>}
                  {u.estadoProduccion === "RECHAZADA" && puede(usuario, "producir") && <button className="b chico" onClick={() => reprocesar(u)}>Reprocesar</button>}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {rechazar && <Rechazar unidad={rechazar} alCerrar={() => setRechazar(null)} alHecho={() => { avisar(`Prenda N.º ${rechazar.numeroEdicion} rechazada`); setRechazar(null); alCambio(); }} />}
    </Lateral>
  );
}

/** Lotes de producción: confección → calidad → QR → a la venta. */
export default function Produccion() {
  const { usuario } = useSesion();
  const avisar = useAvisos();
  const [params, setParams] = useSearchParams();
  const [trabajo, setTrabajo] = useState(null);
  const [detalle, setDetalle] = useState(null);
  const [publicar, setPublicar] = useState(null);
  const { datos, cargando, error, recargar } = useDatos(async () => {
    const [lotes, productos, disenos, qrs, pasos] = await Promise.all([
      leer("/api/production-batches"),
      leer("/api/products"),
      leer("/api/designs").catch(() => []),
      leer("/api/qr-tokens").catch(() => []),
      leer("/api/production-steps").catch(() => []),
    ]);
    const unidades = await Promise.all(lotes.map((l) => leer(`/api/garment-units/production-batch/${l.id}`).catch(() => [])));
    const pasosPor = new Map();
    pasos.forEach((p) => { if (!pasosPor.has(p.garmentUnitId)) pasosPor.set(p.garmentUnitId, []); pasosPor.get(p.garmentUnitId).push(p); });
    return {
      lotes: lotes.map((l, i) => ({ ...l, unidades: unidades[i] })).sort((a, b) => b.id - a.id),
      productos, disenos: new Map(disenos.map((d) => [d.id, d])), qrs: new Map(qrs.map((q) => [q.garmentUnitId, q])), pasos: pasosPor,
    };
  });
  const productos = useMemo(() => new Map((datos?.productos || []).map((p) => [p.id, p])), [datos]);

  /** Aplica un paso a varias prendas mostrando el avance. */
  const correr = async (lote, titulo, lista, tarea) => {
    setTrabajo({ lote: lote.id, titulo, hechas: 0, total: lista.length });
    const r = await enLote(lista, tarea, { alAvanzar: (hechas, total) => setTrabajo((t) => ({ ...t, hechas, total })) });
    setTrabajo(null);
    if (r.errores.length) avisar(`${titulo}: ${r.ok} bien y ${r.errores.length} con error (${r.errores[0].mensaje})`, "mal");
    else avisar(`${titulo}: ${r.ok} prendas listas`, "ok");
    await recargar();
  };

  const iniciar = (lote, c) => correr(lote, "Iniciar producción", c.sinIniciar, (u) => crear("/api/production-steps", {
    garmentUnitId: u.id, nombrePaso: "CONFECCION_Y_ESTAMPADO", observacion: `Lote #${lote.id}`, responsableId: usuario.id,
  }));
  const aCalidad = (lote, c) => correr(lote, "Enviar a calidad", c.enProduccion, async (u) => {
    let ps = datos.pasos.get(u.id) || [];
    if (!ps.length) ps = [await crear("/api/production-steps", { garmentUnitId: u.id, nombrePaso: "CONFECCION_Y_ESTAMPADO", responsableId: usuario.id })];
    for (const p of ps.filter((x) => x.estado !== "COMPLETADO")) await cambiar(`/api/production-steps/${p.id}/complete`, { observacion: "Listo", responsableId: usuario.id });
    await crear(`/api/production-steps/garment-unit/${u.id}/finish`);
  });
  const aprobar = (lote, c) => correr(lote, "Aprobar calidad", c.enCalidad, (u) => crear("/api/quality-reviews", { garmentUnitId: u.id, ...TODO_BIEN }));
  const generarQr = (lote, c) => correr(lote, "Generar QR", c.sinQr, (u) => crear("/api/qr-tokens", { garmentUnitId: u.id }));
  const aLaVenta = (lote, c, destino) => correr(lote, "Publicar", c.porPublicar, (u) => crear("/api/inventory-movements", {
    garmentUnitId: u.id, tipoMovimiento: "TRASLADO", ubicacionOrigen: u.ubicacionActual, ubicacionDestino: destino,
    estadoInventario: "DISPONIBLE", responsableId: usuario.id, observacion: `Lote #${lote.id} listo para la venta`,
  }));

  return (
    <>
      <div className="pag-cab">
        <div><h1>Producción y calidad</h1><p>Cada lote crea prendas numeradas. Pasan por confección, control de calidad y QR antes de salir a la venta.</p></div>
        {puede(usuario, "producir") && <div className="acc"><button className="b oro" onClick={() => setParams({ nuevo: "1" })}>Nuevo lote</button></div>}
      </div>
      {error && <Msj tipo="mal">{error}</Msj>}
      {cargando && !datos && <Cargando />}
      {datos && !datos.lotes.length && <Vacio titulo="Todavía no hay lotes">Crea uno desde un producto activo con “Nuevo lote”.</Vacio>}
      {datos?.lotes.map((l) => {
        const p = productos.get(l.productId), d = datos.disenos.get(l.designId);
        const c = contar(l.unidades, datos.pasos, datos.qrs);
        const pct = (n) => (c.total ? Math.round((n / c.total) * 100) : 0);
        const enMarcha = trabajo?.lote === l.id;
        const foto = d?.imagenUrl ? rutaFoto(d.imagenUrl) : p ? fotoDe(p.slug, p.media) : FOTO_ESPERA;
        return (
          <article key={l.id} className="lote">
            <img src={foto} alt="" />
            <div>
              <h3>Lote #{l.id} · {p?.nombre || "Producto " + l.productId}</h3>
              <div className="meta">{c.total} prendas ({(l.items || []).map((i) => `${i.talla} ${i.cantidad}`).join(" · ")}) · {l.responsable || "sin responsable"} · {fecha(l.fechaCreacion)}</div>
              <div className="etapas" aria-hidden="true">
                <span><i style={{ width: pct(c.total - c.sinIniciar.length) + "%" }} /></span>
                <span><i style={{ width: pct(c.enCalidad.length + c.aprobadas.length + c.rechazadas.length) + "%" }} /></span>
                <span className={c.rechazadas.length ? "mal" : ""}><i style={{ width: pct(c.aprobadas.length) + "%" }} /></span>
                <span><i style={{ width: pct(c.aprobadas.length - c.sinQr.length) + "%" }} /></span>
                <span><i style={{ width: pct(c.publicadas.length) + "%" }} /></span>
              </div>
              <div className="etapas-txt">
                <span>Confección <b>{c.total - c.sinIniciar.length}</b></span>
                <span>Calidad <b>{c.enCalidad.length}</b></span>
                <span>Aprobadas <b>{c.aprobadas.length}</b>{c.rechazadas.length ? <> · <b style={{ color: "var(--mal)" }}>{c.rechazadas.length} rech.</b></> : null}</span>
                <span>Con QR <b>{c.aprobadas.length - c.sinQr.length}</b></span>
                <span>A la venta <b>{c.publicadas.length}</b></span>
              </div>
              {enMarcha ? (
                <div><small className="nota">{trabajo.titulo}… {trabajo.hechas} de {trabajo.total}</small><div className="progreso"><i style={{ width: (trabajo.total ? (trabajo.hechas / trabajo.total) * 100 : 0) + "%" }} /></div></div>
              ) : (
                <div className="fila-b">
                  {c.sinIniciar.length > 0 && puede(usuario, "producir") && <button className="b azul chico" disabled={!!trabajo} onClick={() => iniciar(l, c)}>Iniciar producción ({c.sinIniciar.length})</button>}
                  {c.enProduccion.length > 0 && puede(usuario, "producir") && <button className="b azul chico" disabled={!!trabajo} onClick={() => aCalidad(l, c)}>Enviar a calidad ({c.enProduccion.length})</button>}
                  {c.enCalidad.length > 0 && puede(usuario, "calidad") && <button className="b ok chico" disabled={!!trabajo} onClick={() => aprobar(l, c)}>Aprobar calidad ({c.enCalidad.length})</button>}
                  {c.sinQr.length > 0 && puede(usuario, "producir") && <button className="b oro chico" disabled={!!trabajo} onClick={() => generarQr(l, c)}>Generar QR ({c.sinQr.length})</button>}
                  {c.porPublicar.length > 0 && puede(usuario, "moverInventario") && <button className="b oro chico" disabled={!!trabajo} onClick={() => setPublicar({ l, c })}>Poner a la venta ({c.porPublicar.length})</button>}
                  <button className="b chico" onClick={() => setDetalle(l)}>Ver prendas</button>
                  {c.aprobadas.length - c.sinQr.length > 0 && <Link className="b chico" to={`/admin/produccion/${l.id}/etiquetas`}>Etiquetas QR</Link>}
                </div>
              )}
            </div>
          </article>
        );
      })}
      {params.get("nuevo") && datos && puede(usuario, "producir") && <NuevoLote productos={datos.productos} usuario={usuario} alCerrar={() => setParams({})} alCrear={() => { setParams({}); recargar(); }} />}
      {detalle && datos && <DetalleLote lote={detalle} unidades={datos.lotes.find((x) => x.id === detalle.id)?.unidades || []} pasos={datos.pasos} qrs={datos.qrs} usuario={usuario} alCerrar={() => setDetalle(null)} alCambio={recargar} />}
      {publicar && <ElegirDestino alCerrar={() => setPublicar(null)} alElegir={(dest) => { const x = publicar; setPublicar(null); aLaVenta(x.l, x.c, dest); }} total={publicar.c.porPublicar.length} />}
    </>
  );
}

function ElegirDestino({ total, alCerrar, alElegir }) {
  const [destino, setDestino] = useState("VENTA_ONLINE");
  return (
    <Confirmar titulo={`Poner a la venta ${total} prendas`} etiqueta="Poner a la venta" alCerrar={alCerrar} alAceptar={() => alElegir(destino)}>
      <label className="campo"><span>¿Dónde?</span>
        <select value={destino} onChange={(e) => setDestino(e.target.value)}>
          <option value="VENTA_ONLINE">Tienda online</option>
          <option value="TIENDA_FISICA">Tienda física</option>
          <option value="BODEGA">Bodega (también se venden online)</option>
        </select>
      </label>
    </Confirmar>
  );
}
