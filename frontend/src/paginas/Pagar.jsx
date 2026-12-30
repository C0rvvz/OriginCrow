import { useEffect, useMemo, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import Marco, { Mensaje } from "../componentes/Marco";
import { useSesion } from "../contexto/SesionContext";
import apiClient, { mensajeDeError } from "../api/apiClient";
import { calcularTotales, leerCarrito, leerCupon, vaciarCarrito, guardarCarrito, ENVIO_GRATIS_DESDE } from "../lib/carrito";
import { PRODUCTOS } from "../data/catalogo";
import { rutaFoto } from "../api/tienda";
import { pesos } from "../lib/formato";
import { PasoRobot, useCaptchaActivo } from "../componentes/Captcha";
import { direccionEnLinea } from "../lib/colombia";
import SelectorCiudad from "../componentes/SelectorCiudad";
import CampoDireccion from "../componentes/CampoDireccion";

const porSlug = new Map(PRODUCTOS.map((p) => [p.id, p]));
const TELEFONO_VALIDO = /^[0-9+\s-]{7,20}$/;

export default function Pagar() {
  const { usuario, esCliente } = useSesion();
  const navegar = useNavigate();
  const [bolsa, setBolsa] = useState(leerCarrito);
  const [precios, setPrecios] = useState(new Map());
  const cupon = leerCupon();
  const [datos, setDatos] = useState({ nombreDestinatario: usuario?.nombre || "", telefono: "", direccionEnvio: "", ciudad: "Medellín", notas: "" });
  const [errores, setErrores] = useState({});
  const [error, setError] = useState("");
  const [enviando, setEnviando] = useState(false);
  useEffect(() => { if (usuario?.nombre) setDatos((d) => (d.nombreDestinatario ? d : { ...d, nombreDestinatario: usuario.nombre })); }, [usuario]);

  // Direcciones guardadas en "Mi cuenta": la de por defecto llena el formulario
  const [guardadas, setGuardadas] = useState([]);
  const [elegida, setElegida] = useState(null);
  const usarDireccion = (d) => {
    setElegida(d ? d.id : "otra");
    setErrores({});
    setDatos((x) => d
      ? { ...x, nombreDestinatario: d.destinatario, telefono: d.telefono, direccionEnvio: direccionEnLinea(d), ciudad: d.ciudad, notas: d.indicaciones || x.notas }
      : { ...x, telefono: "", direccionEnvio: "", notas: "" });
  };
  useEffect(() => {
    if (!esCliente) return;
    apiClient.get("/api/auth/perfil/direcciones").then((r) => {
      const lista = r.data || [];
      setGuardadas(lista);
      const principal = lista.find((d) => d.predeterminada) || lista[0];
      if (principal) usarDireccion(principal);
    }).catch(() => { /* sin direcciones guardadas: el formulario queda vacío */ });
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [esCliente]);

  // Precios vigentes del catálogo (el pedido los vuelve a tomar del servidor)
  useEffect(() => {
    apiClient.get("/api/products/active")
      .then((r) => setPrecios(new Map((r.data || []).map((p) => [p.slug, p]))))
      .catch(() => { /* se muestran los del catálogo local */ });
  }, []);

  const lineas = useMemo(() => bolsa.map((i) => {
    const api = precios.get(i.id);
    const local = porSlug.get(i.id);
    return {
      ...i,
      nombre: api?.nombre || local?.nombre || i.id,
      precio: Number(api?.precio ?? local?.precio ?? 0),
      foto: rutaFoto(i.foto || local?.fotos?.[0] || "cuervo-negro"),
    };
  }), [bolsa, precios]);

  const totales = calcularTotales(lineas.reduce((s, l) => s + l.precio, 0), cupon);
  const sinUnidad = lineas.some((l) => !l.unidad);

  const quitar = (clave) => {
    const nueva = bolsa.filter((i) => i.clave !== clave);
    guardarCarrito(nueva);
    setBolsa(nueva);
  };

  const cambiar = (campo) => (e) => {
    setDatos((d) => ({ ...d, [campo]: e.target.value }));
    setErrores((x) => ({ ...x, [campo]: undefined }));
  };

  const validar = () => {
    const e = {};
    if (datos.nombreDestinatario.trim().length < 3) e.nombreDestinatario = "Escribe el nombre de quien recibe.";
    if (!TELEFONO_VALIDO.test(datos.telefono.trim())) e.telefono = "Escribe un celular válido, por ejemplo 300 123 4567.";
    if (datos.direccionEnvio.trim().length < 6) e.direccionEnvio = "Completa la dirección: tipo de vía, número, cruce y placa.";
    if (datos.ciudad.trim().length < 3) e.ciudad = "Elige la ciudad o escríbela en \"Otra\".";
    setErrores(e);
    return Object.keys(e).length === 0;
  };

  const captchaActivo = useCaptchaActivo();
  const [robot, setRobot] = useState({ ver: false, intento: 0, error: "" });

  // tokenRobot llega del paso "¡Ya casi estamos!" (se pide antes de apartar las prendas)
  const enviar = async (e, tokenRobot) => {
    if (e) e.preventDefault();
    setError("");
    if (!validar()) return;
    if (captchaActivo && !tokenRobot) { setRobot((r) => ({ ver: true, intento: r.intento + 1, error: "" })); return; }
    setEnviando(true);
    try {
      const r = await apiClient.post("/api/orders", {
        garmentUnitIds: lineas.map((l) => l.unidad),
        nombreDestinatario: datos.nombreDestinatario.trim(),
        telefono: datos.telefono.trim(),
        direccionEnvio: datos.direccionEnvio.trim(),
        ciudad: datos.ciudad.trim(),
        notas: datos.notas.trim() || null,
        cupon: cupon || null,
      }, tokenRobot ? { headers: { "X-Captcha": tokenRobot } } : undefined);
      vaciarCarrito();
      navegar(`/pedido/${r.data.id}`, { replace: true, state: { recien: true } });
    } catch (err) {
      setEnviando(false);
      if (err.response?.data?.codigo === "CAPTCHA") { setRobot((r) => ({ ver: true, intento: r.intento + 1, error: mensajeDeError(err) })); return; }
      setRobot((r) => ({ ...r, ver: false }));
      setError(mensajeDeError(err, "No pudimos crear el pedido."));
    }
  };

  if (!lineas.length) {
    return (
      <Marco>
        <section className="wrap pagina-vacia">
          <img className="vacio-ilus" src="/img/cuervo/cuervo-bolsa-vacia.webp" alt="" width="170" height="150" />
          <h1 className="titulo">Tu bolsa está vacía</h1>
          <p className="bajada">Cada prenda es numerada: cuando la pagas, es solo tuya.</p>
          <Link className="btn negro" to="/">VER LA TIENDA</Link>
        </section>
      </Marco>
    );
  }

  return (
    <Marco>
      <section className="wrap pagar">
        <div className="pagar-cabeza">
          <p className="sobre">PASO 1 DE 2 · DATOS DE ENVÍO</p>
          <h1 className="titulo">Finalizar compra</h1>
        </div>
        <div className="pagar-grid">
          <div>
            {!usuario && (
              <div className="tarjeta-form">
                <Mensaje tipo="info" titulo="Inicia sesión para pagar">Así tu pedido queda a tu nombre y puedes vincular las prendas cuando lleguen.</Mensaje>
                <div className="fila-btns">
                  <Link className="btn negro" to="/cuenta?volver=/pagar">INICIAR SESIÓN</Link>
                  <Link className="btn linea" to="/cuenta?modo=registro&volver=/pagar">CREAR CUENTA</Link>
                </div>
              </div>
            )}
            {usuario && !esCliente && (
              <Mensaje tipo="aviso" titulo="Esta es una cuenta del equipo">Para comprar en la tienda, usa una cuenta de cliente.</Mensaje>
            )}
            {esCliente && robot.ver && (
              <div className="tarjeta-form">
                {enviando ? (
                  <div className="paso-robot"><h2>Apartando tus prendas…</h2><div className="cargando-lista" aria-busy="true"><i /><i /><i /></div></div>
                ) : (
                  <PasoRobot key={robot.intento} titulo="Finalizar compra" error={robot.error}
                    alToken={(t) => enviar(null, t)} alVolver={() => setRobot((r) => ({ ...r, ver: false, error: "" }))} />
                )}
              </div>
            )}
            {esCliente && !robot.ver && (
              <form className="tarjeta-form" onSubmit={enviar} noValidate>
                {guardadas.length > 0 && (
                  <fieldset className="dir-guardadas">
                    <legend>Enviar a</legend>
                    {guardadas.map((d) => (
                      <label key={d.id} className={elegida === d.id ? "activa" : ""}>
                        <input type="radio" name="dir-guardada" checked={elegida === d.id} onChange={() => usarDireccion(d)} />
                        <span><b>{d.alias}</b><small>{direccionEnLinea(d)}, {d.ciudad}</small></span>
                      </label>
                    ))}
                    <label className={elegida === "otra" ? "activa" : ""}>
                      <input type="radio" name="dir-guardada" checked={elegida === "otra"} onChange={() => usarDireccion(null)} />
                      <span><b>Otra dirección</b><small>Escríbela abajo</small></span>
                    </label>
                  </fieldset>
                )}
                {[
                  ["nombreDestinatario", "Nombre de quien recibe", "name", "text"],
                  ["telefono", "Celular", "tel", "tel"],
                  ["direccionEnvio", "Dirección", "street-address", "text"],
                  ["ciudad", "Ciudad", "address-level2", "text"],
                ].map(([campo, etiqueta, auto, tipo]) => (
                  <div key={campo} className={"campo" + (errores[campo] ? " con-error" : "")}>
                    <label htmlFor={campo} id={campo + "-et"}>{etiqueta}</label>
                    {campo === "ciudad" ? (
                      <SelectorCiudad id={campo} value={datos.ciudad} onChange={(v) => cambiar("ciudad")({ target: { value: v } })} invalido={!!errores.ciudad} describedBy={"e-" + campo} />
                    ) : campo === "direccionEnvio" ? (
                      <CampoDireccion id={campo} conComplemento value={datos.direccionEnvio} onChange={(v) => cambiar("direccionEnvio")({ target: { value: v } })} invalido={!!errores.direccionEnvio} describedBy={"e-" + campo} />
                    ) : (
                      <input id={campo} type={tipo} autoComplete={auto} value={datos[campo]} onChange={cambiar(campo)} aria-invalid={!!errores[campo]} aria-describedby={"e-" + campo} />
                    )}
                    <small id={"e-" + campo}>{errores[campo]}</small>
                  </div>
                ))}
                <div className="campo">
                  <label htmlFor="notas">Notas para la entrega <span className="opcional">(opcional)</span></label>
                  <textarea id="notas" rows="2" maxLength="500" value={datos.notas} onChange={cambiar("notas")} placeholder="Torre, apartamento, horario…" />
                </div>
                {sinUnidad && <Mensaje tipo="aviso">Hay prendas de la vista previa en tu bolsa. Vuelve a la tienda y agrégalas otra vez.</Mensaje>}
                {error && <Mensaje tipo="mal" titulo="No se pudo crear el pedido">{error} Si una prenda se agotó, vuelve a la tienda y elige otra talla.</Mensaje>}
                <button className="btn negro ancho" disabled={enviando || sinUnidad} aria-busy={enviando}>{enviando ? "APARTANDO TUS PRENDAS…" : `CONTINUAR AL PAGO · ${pesos(totales.total)}`}</button>
                <p className="nota-reserva">Al continuar, tus prendas quedan reservadas 30 minutos mientras pagas y aceptas los <Link to="/terminos">términos y condiciones</Link>.</p>
              </form>
            )}
          </div>
          <aside className="resumen-pedido" aria-label="Resumen de tu bolsa">
            <h2>TU BOLSA <sup>{lineas.length}</sup></h2>
            <ul>
              {lineas.map((l) => (
                <li key={l.clave}>
                  <img src={l.foto} alt="" />
                  <div>
                    <b>{l.nombre}</b>
                    <small>Talla {l.talla}{l.edicion ? ` · Pieza N.º ${String(l.edicion).padStart(2, "0")}` : ""}</small>
                    <button type="button" className="quitar" onClick={() => quitar(l.clave)} aria-label={`Quitar ${l.nombre} de la bolsa`}><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13M10 11v6M14 11v6" /></svg>Quitar</button>
                  </div>
                  <span>{pesos(l.precio)}</span>
                </li>
              ))}
            </ul>
            <div className="fila"><span>Subtotal</span><span>{pesos(totales.subtotal)}</span></div>
            {totales.descuento > 0 && <div className="fila desc"><span>Descuento ({cupon})</span><span>−{pesos(totales.descuento)}</span></div>}
            <div className="fila"><span>Envío</span><span>{totales.envio ? pesos(totales.envio) : "Gratis"}</span></div>
            {totales.envio > 0 && <p className="falta">Te faltan {pesos(ENVIO_GRATIS_DESDE - totales.subtotal)} para el envío gratis.</p>}
            <div className="fila total"><span>TOTAL</span><span>{pesos(totales.total)}</span></div>
          </aside>
        </div>
      </section>
    </Marco>
  );
}
