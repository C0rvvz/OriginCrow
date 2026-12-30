import { useCallback, useEffect, useRef, useState } from "react";
import { Link, useLocation, useParams } from "react-router-dom";
import Marco, { Mensaje } from "../componentes/Marco";
import { useSesion } from "../contexto/SesionContext";
import apiClient, { mensajeDeError } from "../api/apiClient";
import { fotoDe, productosPorId } from "../api/tienda";
import { ESTADOS_PEDIDO, METODOS_PAGO, fechaCorta, fechaHora, pesos, refPedido, tituloPedido } from "../lib/formato";
import { PasoRobot, useCaptchaActivo } from "../componentes/Captcha";
import { transportadora } from "../lib/transportadoras";

function Cuenta({ segundos, alTerminar }) {
  const [quedan, setQuedan] = useState(segundos);
  const fin = useRef(alTerminar);
  fin.current = alTerminar;
  useEffect(() => {
    setQuedan(segundos);
    const inicio = Date.now();
    const id = setInterval(() => {
      const q = Math.max(0, segundos - Math.floor((Date.now() - inicio) / 1000));
      setQuedan(q);
      if (q === 0) { clearInterval(id); fin.current?.(); }
    }, 1000);
    return () => clearInterval(id);
  }, [segundos]);
  const m = Math.floor(quedan / 60), s = String(quedan % 60).padStart(2, "0");
  return (
    <div className={"reloj-reserva" + (quedan < 300 ? " poco" : "")} role="timer" aria-live="off">
      <span>Tus prendas están apartadas</span>
      <b>{m}:{s}</b>
    </div>
  );
}

/* íconos genéricos de cada medio de pago (sin logos de marcas) y una línea de ayuda */
const ICONO_METODO = {
  NEQUI: <><rect x="7" y="2.5" width="10" height="19" rx="2.5" /><path d="M11 18.5h2" /></>,
  PSE: <><path d="M3 9.5 12 4l9 5.5M5 10v8M9.5 10v8M14.5 10v8M19 10v8M3 20.5h18" /></>,
  TARJETA: <><rect x="3" y="6" width="18" height="13" rx="2" /><path d="M3 10h18M7 15h4" /></>,
  DAVIPLATA: <><path d="M4 7.5A2.5 2.5 0 0 1 6.5 5H18v3" /><rect x="4" y="7.5" width="16" height="11.5" rx="2.5" /><circle cx="16" cy="13.2" r="1.3" /></>,
};
const DETALLE_METODO = { NEQUI: "Desde tu celular", PSE: "Débito a tu banco", TARJETA: "Crédito o débito", DAVIPLATA: "Billetera digital" };

export default function Pedido() {
  const { id } = useParams();
  const { sesion } = useSesion();
  const ubicacion = useLocation();
  const [pedido, setPedido] = useState(null);
  const [productos, setProductos] = useState(new Map());
  const [error, setError] = useState("");
  const [metodo, setMetodo] = useState("NEQUI");
  const [resultado, setResultado] = useState("APROBADO");
  const [accion, setAccion] = useState("");
  const [aviso, setAviso] = useState(ubicacion.state?.recien ? { tipo: "ok", titulo: "Pedido creado", texto: "Ahora paga para que las prendas queden a tu nombre." } : null);

  const cargar = useCallback(() => apiClient.get(`/api/orders/${id}`)
    .then((r) => { setPedido(r.data); setError(""); })
    .catch((e) => setError(e.response?.status === 404 ? "No encontramos este pedido." : mensajeDeError(e))), [id]);
  useEffect(() => { if (sesion) { cargar(); productosPorId().then(setProductos); } }, [sesion, cargar]);

  const captchaActivo = useCaptchaActivo();
  const [robot, setRobot] = useState({ ver: false, intento: 0, error: "" });

  // tokenRobot llega del paso "¡Ya casi estamos!" (se pide antes de cada pago)
  const pagar = async (e, tokenRobot) => {
    if (e) e.preventDefault();
    if (captchaActivo && !tokenRobot) { setAviso(null); setRobot((r) => ({ ver: true, intento: r.intento + 1, error: "" })); return; }
    setAccion("pagando");
    setAviso(null);
    try {
      const r = await apiClient.post(`/api/orders/${id}/pay`, { metodoPago: metodo, simularResultado: resultado },
        tokenRobot ? { headers: { "X-Captcha": tokenRobot } } : undefined);
      setRobot((x) => ({ ...x, ver: false }));
      setPedido(r.data);
      setAviso(r.data.estado === "PAGADO"
        ? { tipo: "ok", titulo: "¡Pago aprobado!", texto: "Tus prendas ya son tuyas. Cuando lleguen, escanea su QR para vincularlas a tu perfil." }
        : { tipo: "mal", titulo: "El pago no pasó", texto: "El pedido se canceló y las prendas volvieron a la tienda. Puedes intentarlo otra vez desde la bolsa." });
    } catch (err) {
      if (err.response?.data?.codigo === "CAPTCHA") { setRobot((r) => ({ ver: true, intento: r.intento + 1, error: mensajeDeError(err) })); return; }
      setRobot((x) => ({ ...x, ver: false }));
      setAviso({ tipo: "mal", titulo: "No se pudo pagar", texto: mensajeDeError(err) });
      cargar();
    } finally {
      setAccion("");
    }
  };

  const [confirmar, setConfirmar] = useState(false);
  const cancelar = async () => {
    setConfirmar(false);
    setAccion("cancelando");
    try {
      const r = await apiClient.post(`/api/orders/${id}/cancel`, { motivo: "Cancelado por el cliente" });
      setPedido(r.data);
      setAviso({ tipo: "info", titulo: "Pedido cancelado", texto: "Liberamos las prendas." });
    } catch (err) {
      setAviso({ tipo: "mal", titulo: "No se pudo cancelar", texto: mensajeDeError(err) });
    } finally {
      setAccion("");
    }
  };

  if (!sesion) {
    return (
      <Marco>
        <section className="wrap pagina-vacia">
          <h1 className="titulo">Inicia sesión</h1>
          <p className="bajada">Para ver este pedido entra con la cuenta con la que compraste.</p>
          <Link className="btn negro" to={`/cuenta?volver=/pedido/${id}`}>INICIAR SESIÓN</Link>
        </section>
      </Marco>
    );
  }

  if (error) {
    return (
      <Marco>
        <section className="wrap pagina-vacia">
          <h1 className="titulo">Pedido no disponible</h1>
          <Mensaje tipo="mal">{error}</Mensaje>
          <Link className="btn negro" to="/cuenta?ver=pedidos">MIS PEDIDOS</Link>
        </section>
      </Marco>
    );
  }

  if (!pedido) return <Marco><section className="wrap"><div className="cargando-lista" aria-busy="true"><i /><i /><i /></div></section></Marco>;

  const estado = ESTADOS_PEDIDO[pedido.estado] || { texto: pedido.estado, clase: "info" };
  const pendiente = pedido.estado === "PENDIENTE_PAGO";

  return (
    <Marco>
      <section className="wrap pedido">
        <div className="pagar-cabeza">
          <p className="sobre">{pendiente ? "PASO 2 DE 2 · PAGO" : "MI PEDIDO"}</p>
          <h1 className="titulo">{tituloPedido(pedido)}</h1>
          <p className="bajada"><span className="ref-pedido" translate="no">Ref. {refPedido(pedido)}</span> · {fechaCorta(pedido.fechaCreacion)} · <span className={"etiqueta-estado est-" + estado.clase}>{estado.texto}</span></p>
        </div>
        {aviso && <Mensaje tipo={aviso.tipo} titulo={aviso.titulo}>{aviso.texto}</Mensaje>}
        <div className="pagar-grid">
          <div>
            {pendiente && pedido.segundosParaPagar != null && <Cuenta segundos={pedido.segundosParaPagar} alTerminar={cargar} />}
            {pendiente && robot.ver && (
              <div className="tarjeta-form">
                {accion === "pagando" ? (
                  <div className="paso-robot"><h2>Procesando el pago…</h2><div className="cargando-lista" aria-busy="true"><i /><i /><i /></div></div>
                ) : (
                  <PasoRobot key={robot.intento} titulo={`Pagar ${pesos(pedido.total)}`} error={robot.error}
                    alToken={(t) => pagar(null, t)} alVolver={() => setRobot((r) => ({ ...r, ver: false, error: "" }))} />
                )}
              </div>
            )}
            {pendiente && !robot.ver && (
              <form className="tarjeta-form pago-prueba" onSubmit={pagar}>
                <h2>Método de pago</h2>
                <div className="metodos" role="radiogroup" aria-label="Método de pago">
                  {METODOS_PAGO.map(([v, t]) => (
                    <label key={v} className={metodo === v ? "elegido" : ""}>
                      <input type="radio" name="metodo" value={v} checked={metodo === v} onChange={() => setMetodo(v)} />
                      <span className="met-ico" aria-hidden="true"><svg viewBox="0 0 24 24">{ICONO_METODO[v]}</svg></span>
                      <b>{t}</b>
                      <small>{DETALLE_METODO[v]}</small>
                      <span className="met-chulo" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="m6 12.5 4 4 8-9" /></svg></span>
                    </label>
                  ))}
                </div>
                <fieldset className="sandbox">
                  <legend>Pago de prueba (no se cobra dinero)</legend>
                  <p>La pasarela real se conecta más adelante. Elige qué respondería:</p>
                  <div className="sandbox-opciones">
                    <label className="sb-op sb-ok">
                      <input type="radio" name="resultado" value="APROBADO" checked={resultado === "APROBADO"} onChange={() => setResultado("APROBADO")} />
                      <span className="sb-ico" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="m6 12.5 4 4 8-9" /></svg></span>
                      <span className="sb-txt"><b>Aprobado</b><small>El pedido queda pagado y las prendas a tu nombre.</small></span>
                    </label>
                    <label className="sb-op sb-no">
                      <input type="radio" name="resultado" value="RECHAZADO" checked={resultado === "RECHAZADO"} onChange={() => setResultado("RECHAZADO")} />
                      <span className="sb-ico" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="M7 7l10 10M17 7 7 17" /></svg></span>
                      <span className="sb-txt"><b>Rechazado</b><small>El pago falla y el pedido se cancela.</small></span>
                    </label>
                  </div>
                </fieldset>
                <button className="btn negro ancho" disabled={!!accion} aria-busy={accion === "pagando"}>{accion === "pagando" ? "PROCESANDO…" : `PAGAR ${pesos(pedido.total)}`}</button>
                {!confirmar && <button type="button" className="btn linea peligro-linea ancho cancelar-pedido" onClick={() => setConfirmar(true)} disabled={!!accion}><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M7 7l10 10M17 7 7 17" /></svg>CANCELAR PEDIDO</button>}
                {confirmar && (
                  <div className="confirmar" role="alertdialog" aria-label="Confirmar cancelación">
                    <p>¿Cancelar el pedido? Las prendas vuelven a la tienda y otra persona puede comprarlas.</p>
                    <div className="fila-btns">
                      <button type="button" className="btn linea" onClick={() => setConfirmar(false)}>NO, SEGUIR</button>
                      <button type="button" className="btn peligro" onClick={cancelar}>SÍ, CANCELAR</button>
                    </div>
                  </div>
                )}
              </form>
            )}
            {!pendiente && <EstadoPedido pedido={pedido} alCambiar={setPedido} />}
          </div>
          <aside className="resumen-pedido" aria-label="Prendas del pedido">
            <h2>PRENDAS <sup>{pedido.items.length}</sup></h2>
            <ul>
              {pedido.items.map((i) => {
                const prod = productos.get(i.productId);
                return (
                  <li key={i.id}>
                    <img src={fotoDe(prod?.slug, prod?.media)} alt="" />
                    <div>
                      <b>{i.nombreProducto}</b>
                      <small>Talla {i.talla} · Pieza N.º {String(i.numeroEdicion ?? "").padStart(2, "0")}</small>
                    </div>
                    <span>{pesos(i.precioUnitario)}</span>
                  </li>
                );
              })}
            </ul>
            <div className="fila"><span>Subtotal</span><span>{pesos(pedido.subtotal)}</span></div>
            {Number(pedido.descuento) > 0 && <div className="fila desc"><span>Descuento ({pedido.cupon})</span><span>−{pesos(pedido.descuento)}</span></div>}
            <div className="fila"><span>Envío</span><span>{Number(pedido.envio) ? pesos(pedido.envio) : "Gratis"}</span></div>
            <div className="fila total"><span>TOTAL</span><span>{pesos(pedido.total)}</span></div>
          </aside>
        </div>
      </section>
    </Marco>
  );
}

/* ---------- Estado del pedido ya pagado o cancelado: aviso de color, seguimiento por pasos, entrega y pago ---------- */
const PASOS = [["PENDIENTE_PAGO", "Pedido creado"], ["PAGADO", "Pagado"], ["ENVIADO", "Enviado"], ["ENTREGADO", "Entregado"]];
const AVISO_ESTADO = {
  PAGADO: { titulo: "¡Pago aprobado!", texto: "Estamos preparando tus prendas. Te avisamos cuando salgan.", clase: "ok" },
  ENVIADO: { titulo: "Tu pedido va en camino", texto: "Ya salió de nuestra bodega.", clase: "info" },
  ENTREGADO: { titulo: "Pedido entregado", texto: "Escanea el QR de cada prenda para vincularla a tu perfil.", clase: "ok" },
  CANCELADO: { titulo: "Pedido cancelado", texto: "Las prendas volvieron a la tienda.", clase: "mal" },
};
const ICONOS = {
  ok: <path d="m6 12.5 4 4 8-9" />,
  info: <><path d="M3 7h11v9H3zM14 10h4l3 3v3h-7" /><circle cx="7" cy="17.5" r="1.6" /><circle cx="17" cy="17.5" r="1.6" /></>,
  mal: <path d="M7 7l10 10M17 7 7 17" />,
};
const nombreMetodo = (m) => (METODOS_PAGO.find(([v]) => v === m) || [m, m])[1];
// el motivo que guarda el servidor dice "sandbox"; para el cliente es el pago de prueba
const motivoLegible = (m) => (m || "").replace(/\s*\(sandbox\)/i, " (pago de prueba)");

/* Detalle del envío: lo marca el equipo paso a paso mientras el pedido va en camino */
const PASOS_ENVIO = [
  ["fechaEnvio", "Salió de nuestra bodega"],
  ["fechaRecogido", "Lo recogió la transportadora"],
  ["fechaEnCamino", "En camino"],
  ["fechaEnCiudad", "Llegó a tu ciudad"],
  ["fechaEnReparto", "Salió a reparto: llega hoy"],
];

/** Transportadora y número de guía, con enlace a la página oficial de rastreo de la empresa. */
function Rastreo({ pedido }) {
  const t = transportadora(pedido.transportadora);
  const [copiada, setCopiada] = useState(false);
  const copiar = async () => {
    try { await navigator.clipboard.writeText(pedido.numeroGuia); setCopiada(true); setTimeout(() => setCopiada(false), 2200); } catch { /* sin portapapeles: la guía queda visible */ }
  };
  if (t?.sinGuia) {
    return (
      <section className="rastreo">
        <div className="rs-dato"><span className="rs-et">Quién lo lleva</span><b>{t.nombre}</b></div>
        <p className="rs-nota">Te escribimos al {pedido.telefono} cuando vaya en camino.</p>
      </section>
    );
  }
  return (
    <section className="rastreo">
      <div className="rs-dato"><span className="rs-et">Transportadora</span><b>{t ? t.nombre : "Por confirmar"}</b></div>
      {pedido.numeroGuia ? (
        <div className="rs-dato">
          <span className="rs-et">N.º de guía</span>
          <span className="rs-guia">
            <b>{pedido.numeroGuia}</b>
            <button type="button" className="rs-copiar" onClick={copiar} aria-label="Copiar número de guía" title="Copiar número de guía">
              {copiada
                ? <svg viewBox="0 0 24 24" aria-hidden="true"><path d="m5 12.5 4.5 4.5L19 7.5" /></svg>
                : <svg viewBox="0 0 24 24" aria-hidden="true"><rect x="8" y="8" width="12" height="12" rx="2" /><path d="M16 8V6a2 2 0 0 0-2-2H6a2 2 0 0 0-2 2v8a2 2 0 0 0 2 2h2" /></svg>}
            </button>
            <span className="rs-copiado" role="status">{copiada ? "Copiada" : ""}</span>
          </span>
        </div>
      ) : (
        <div className="rs-dato"><span className="rs-et">N.º de guía</span><span className="rs-pend">Te lo mostramos aquí apenas lo tengamos</span></div>
      )}
      {t?.rastreo && pedido.numeroGuia && (
        <a className="btn rs-ir" href={t.rastreo} target="_blank" rel="noopener noreferrer" onClick={copiar}>
          Rastrear en {t.nombre}
          <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M14 4h6v6M20 4l-9 9M18 14v5a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V7a1 1 0 0 1 1-1h5" /></svg>
        </a>
      )}
      {t?.rastreo && pedido.numeroGuia && <p className="rs-nota">Al abrir la página de {t.nombre} copiamos tu guía: solo pégala en su buscador.</p>}
    </section>
  );
}

function DetalleEnvio({ pedido }) {
  const ultimo = PASOS_ENVIO.reduce((u, [k], i) => (pedido[k] ? i : u), -1);
  return (
    <section className="envio-linea" aria-label="Detalle del envío">
      <h3>Detalle del envío</h3>
      <ol>
        {PASOS_ENVIO.map(([k, nombre], i) => {
          const hecho = !!pedido[k];
          return (
            <li key={k} className={(hecho ? "hecho" : "") + (i === ultimo ? " actual" : "")} aria-current={i === ultimo ? "step" : undefined}>
              <span className="marca" aria-hidden="true" />
              <div>
                <b>{nombre}</b>
                <small>{hecho ? fechaHora(pedido[k]) : "Pendiente"}</small>
                {i === ultimo && pedido.notaEnvio && <p className="nota-envio">{pedido.notaEnvio}</p>}
              </div>
            </li>
          );
        })}
      </ol>
    </section>
  );
}

/* Pedido que figura entregado: si no llegó, el cliente avisa y ve aquí la respuesta del equipo */
function NoMeLlego({ pedido, alCambiar }) {
  const [abierto, setAbierto] = useState(false);
  const [motivo, setMotivo] = useState("");
  const [error, setError] = useState("");
  const [enviando, setEnviando] = useState(false);
  const enviar = async (e) => {
    e.preventDefault();
    if (motivo.trim().length < 10) { setError("Cuéntanos un poco más (mínimo 10 caracteres)."); return; }
    setEnviando(true);
    setError("");
    try {
      const r = await apiClient.post(`/api/orders/${pedido.id}/not-received`, { motivo: motivo.trim() });
      alCambiar(r.data);
      setAbierto(false);
      setMotivo("");
    } catch (er) {
      setError(mensajeDeError(er, "No pudimos enviar tu aviso."));
    } finally {
      setEnviando(false);
    }
  };

  return (
    <div className="no-llego">
      {pedido.reclamoEstado === "ABIERTO" && (
        <Mensaje tipo="aviso" titulo="Estamos revisando tu aviso">
          Nos contaste el {fechaHora(pedido.fechaReclamo)} que no te llegó. Lo revisamos con la transportadora y te respondemos aquí mismo.
        </Mensaje>
      )}
      {pedido.reclamoEstado === "RESUELTO" && (
        <Mensaje tipo="info" titulo="Te respondimos">
          {pedido.reclamoRespuesta}
        </Mensaje>
      )}
      {pedido.puedeReclamar && !abierto && (
        <button type="button" className="no-llego-btn" onClick={() => setAbierto(true)}>
          <svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="12" cy="12" r="9" /><path d="M12 7.5v5.5M12 16.5v.01" /></svg>
          {pedido.reclamoEstado === "RESUELTO" ? "¿Sigue sin llegar? Avísanos otra vez" : "¿Figura entregado y no te llegó? Avísanos"}
        </button>
      )}
      {abierto && (
        <form className="no-llego-form" onSubmit={enviar} noValidate>
          <label htmlFor="motivo-no-llego"><b>Cuéntanos qué pasó</b><small>Por ejemplo: nadie llamó, en portería no hay nada, llegó otro paquete…</small></label>
          <textarea id="motivo-no-llego" rows={3} maxLength={500} value={motivo} onChange={(e) => { setMotivo(e.target.value); setError(""); }}
            aria-invalid={!!error} aria-describedby="e-motivo-no-llego" autoFocus />
          <small id="e-motivo-no-llego" className="err">{error}</small>
          <div className="fila-btns">
            <button className="btn peligro" disabled={enviando} aria-busy={enviando}>{enviando ? "ENVIANDO…" : "ENVIAR AVISO"}</button>
            <button type="button" className="btn linea" onClick={() => { setAbierto(false); setError(""); }}>CANCELAR</button>
          </div>
        </form>
      )}
    </div>
  );
}

function EstadoPedido({ pedido, alCambiar }) {
  const aviso = AVISO_ESTADO[pedido.estado] || { titulo: "Estado del pedido", texto: "", clase: "info" };
  const cancelado = pedido.estado === "CANCELADO";
  const actual = PASOS.findIndex(([e]) => e === pedido.estado);
  const pasos = cancelado ? [["PENDIENTE_PAGO", "Pedido creado"], ["CANCELADO", "Cancelado"]] : PASOS;
  return (
    <div className="tarjeta-form envio-info">
      <div className={"estado-aviso est-" + aviso.clase}>
        <span className="estado-ico" aria-hidden="true"><svg viewBox="0 0 24 24">{ICONOS[aviso.clase]}</svg></span>
        <div>
          <b>{aviso.titulo}</b>
          <p>{cancelado && pedido.motivoCancelacion ? motivoLegible(pedido.motivoCancelacion) + ". " + aviso.texto : aviso.texto}</p>
        </div>
      </div>

      <ol className={"seguimiento" + (cancelado ? " cancelado" : "")} aria-label="Seguimiento del pedido">
        {pasos.map(([e, nombre], i) => {
          const hecho = cancelado ? true : i <= actual;
          const es = cancelado ? i === 1 : i === actual;
          return (
            <li key={e} className={(hecho ? "hecho" : "") + (es ? " actual" : "")} aria-current={es ? "step" : undefined}>
              <span className="punto" aria-hidden="true">{cancelado && i === 1 ? "✕" : hecho ? "✓" : i + 1}</span>
              <span className="nombre">{nombre}</span>
            </li>
          );
        })}
      </ol>

      {pedido.estado === "ENVIADO" && <DetalleEnvio pedido={pedido} />}
      {(pedido.estado === "ENVIADO" || pedido.estado === "ENTREGADO") && (pedido.transportadora || pedido.numeroGuia) && <Rastreo pedido={pedido} />}
      {pedido.estado === "ENTREGADO" && <NoMeLlego pedido={pedido} alCambiar={alCambiar} />}

      <div className="envio-bloques">
        <section className="envio-bloque">
          <h3><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 21s-7-6.2-7-11.5A7 7 0 0 1 19 9.5C19 14.8 12 21 12 21Z" /><circle cx="12" cy="9.5" r="2.5" /></svg>Entrega</h3>
          <p className="quien">{pedido.nombreDestinatario}</p>
          <p>{pedido.direccionEnvio}</p>
          <p>{pedido.ciudad}</p>
          <p className="tel">{pedido.telefono}</p>
        </section>
        {pedido.metodoPago && (
          <section className="envio-bloque">
            <h3><svg viewBox="0 0 24 24" aria-hidden="true"><rect x="3" y="6" width="18" height="13" rx="2" /><path d="M3 10h18M7 15h4" /></svg>Pago</h3>
            <p className="quien">{nombreMetodo(pedido.metodoPago)}</p>
            {pedido.referenciaPago && <p className="ref">Ref. {pedido.referenciaPago}</p>}
            <p className={"pago-estado est-" + aviso.clase}>{cancelado ? "No se cobró nada" : "Pago aprobado"}</p>
          </section>
        )}
      </div>

      {pedido.estado === "PAGADO" && (
        <p className="consejo-qr"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 4h6v6H4zM14 4h6v6h-6zM4 14h6v6H4zM14 14h2v2h-2zM18 14h2v2h-2zM14 18h2v2h-2zM18 18h2v2h-2z" /></svg>Cuando te llegue, escanea el QR de cada prenda para vincularla a tu perfil.</p>
      )}

      <div className="fila-btns">
        <Link className="btn negro" to="/cuenta?ver=pedidos">MIS PEDIDOS</Link>
        <Link className="btn linea" to="/">SEGUIR COMPRANDO</Link>
      </div>
    </div>
  );
}
