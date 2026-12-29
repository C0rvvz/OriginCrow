import { useCallback, useEffect, useRef, useState } from "react";
import { Link, useLocation, useParams } from "react-router-dom";
import Marco, { Mensaje } from "../componentes/Marco";
import { useSesion } from "../contexto/SesionContext";
import apiClient, { mensajeDeError } from "../api/apiClient";
import { fotoDe, productosPorId } from "../api/tienda";
import { ESTADOS_PEDIDO, METODOS_PAGO, fechaCorta, pesos } from "../lib/formato";
import { PasoRobot, useCaptchaActivo } from "../componentes/Captcha";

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
          <h1 className="titulo">Pedido #{pedido.id}</h1>
          <p className="bajada">{fechaCorta(pedido.fechaCreacion)} · <span className={"etiqueta-estado est-" + estado.clase}>{estado.texto}</span></p>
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
                      {t}
                    </label>
                  ))}
                </div>
                <fieldset className="sandbox">
                  <legend>Pago de prueba (no se cobra dinero)</legend>
                  <p>La pasarela real se conecta más adelante. Elige qué respondería:</p>
                  <label><input type="radio" name="resultado" value="APROBADO" checked={resultado === "APROBADO"} onChange={() => setResultado("APROBADO")} /> Aprobado</label>
                  <label><input type="radio" name="resultado" value="RECHAZADO" checked={resultado === "RECHAZADO"} onChange={() => setResultado("RECHAZADO")} /> Rechazado <small>(cancela el pedido)</small></label>
                </fieldset>
                <button className="btn negro ancho" disabled={!!accion}>{accion === "pagando" ? "PROCESANDO…" : `PAGAR ${pesos(pedido.total)}`}</button>
                {!confirmar && <button type="button" className="btn-texto" onClick={() => setConfirmar(true)} disabled={!!accion}>Cancelar pedido</button>}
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
            {!pendiente && (
              <div className="tarjeta-form envio-info">
                <h2>Envío</h2>
                <p><b>{pedido.nombreDestinatario}</b><br />{pedido.direccionEnvio}, {pedido.ciudad}<br />{pedido.telefono}</p>
                {pedido.numeroGuia && <p>Guía: <b>{pedido.numeroGuia}</b></p>}
                {pedido.metodoPago && <p>Pago: {pedido.metodoPago}{pedido.referenciaPago ? ` · ${pedido.referenciaPago}` : ""}</p>}
                {pedido.motivoCancelacion && <p className="motivo">{pedido.motivoCancelacion}</p>}
                {pedido.estado === "PAGADO" && <p>Cuando te llegue, escanea el QR de cada prenda para vincularla a tu perfil.</p>}
                <div className="fila-btns">
                  <Link className="btn negro" to="/cuenta?ver=pedidos">MIS PEDIDOS</Link>
                  <Link className="btn linea" to="/">SEGUIR COMPRANDO</Link>
                </div>
              </div>
            )}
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
