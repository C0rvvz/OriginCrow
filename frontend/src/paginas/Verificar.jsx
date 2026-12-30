import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import Marco, { Mensaje } from "../componentes/Marco";
import { useSesion } from "../contexto/SesionContext";
import apiClient, { mensajeDeError } from "../api/apiClient";
import { fotoDe } from "../api/tienda";
import CodigoQR from "../componentes/CodigoQR";
import { fechaCorta } from "../lib/formato";

const COMERCIAL = {
  DISPONIBLE: "En la tienda",
  RESERVADA: "Apartada en un pedido",
  VENDIDA: "Vendida",
  ENTREGADA: "Entregada a su dueño",
  NO_DISPONIBLE: "Aún no sale a la venta",
};

const SIGLA_DOC = { CC: "C.C.", CE: "C.E.", TI: "T.I.", PP: "Pasaporte", NIT: "NIT" };
// el documento se ve solo a medias: la ficha se puede mostrar o compartir en una captura
const docOculto = (tipo, numero) => (numero ? `${SIGLA_DOC[tipo] || tipo || "Doc."} •••• ${String(numero).slice(-4)}` : "");

export default function Verificar() {
  const { token } = useParams();
  const codigo = decodeURIComponent(token || "").trim().toUpperCase();
  const { sesion, esCliente } = useSesion();
  const [r, setR] = useState({ estado: "cargando" });
  const [producto, setProducto] = useState(null);
  const [vinculo, setVinculo] = useState({ estado: "", texto: "" });
  const [dueno, setDueno] = useState(null); // solo cuando la prenda es del cliente que la mira

  useEffect(() => {
    let vivo = true;
    setR({ estado: "cargando" });
    const pedir = esCliente
      ? apiClient.get(`/api/my-garments/verify/${encodeURIComponent(codigo)}`).then((x) => ({ prenda: x.data.prenda, ...x.data }))
      : Promise.all([
          apiClient.get(`/api/public/qr/${encodeURIComponent(codigo)}/authenticity`),
          apiClient.get(`/api/public/qr/${encodeURIComponent(codigo)}/owner`).catch(() => ({ data: { registrada: false } })),
        ]).then(([a, o]) => ({
          prenda: a.data,
          registrada: o.data.registrada,
          esMia: false,
          sePuedeVincular: !o.data.registrada && ["VENDIDA", "ENTREGADA"].includes(a.data.estadoComercial),
        }));
    pedir
      .then((datos) => {
        if (!vivo) return;
        setR({ estado: "ok", ...datos });
        apiClient.get(`/api/products/${datos.prenda.productId}`).then((p) => vivo && setProducto(p.data)).catch(() => {});
      })
      .catch((e) => {
        if (!vivo) return;
        const s = e.response?.status;
        setR({ estado: s === 404 ? "no-encontrada" : s === 400 ? "inactiva" : "error", texto: mensajeDeError(e) });
      });
    return () => { vivo = false; };
  }, [codigo, esCliente]);

  const vincular = async () => {
    setVinculo({ estado: "cargando", texto: "" });
    try {
      await apiClient.post("/api/my-garments", { token: codigo });
      setVinculo({ estado: "ok", texto: "Listo: esta prenda ya está a tu nombre." });
      setR((x) => ({ ...x, registrada: true, esMia: true, sePuedeVincular: false }));
    } catch (e) {
      setVinculo({ estado: "mal", texto: mensajeDeError(e, "No pudimos vincular la prenda.") });
    }
  };

  // si la prenda es suya, traemos su nombre, documento y la fecha en que la vinculó
  useEffect(() => {
    if (!(r.estado === "ok" && r.esMia)) { setDueno(null); return undefined; }
    let vivo = true;
    Promise.all([
      apiClient.get("/api/auth/perfil"),
      apiClient.get("/api/my-garments").catch(() => ({ data: [] })),
    ]).then(([perfil, prendas]) => {
      if (!vivo) return;
      const mia = (prendas.data || []).find((g) => (g.token || "").toUpperCase() === codigo);
      setDueno({ nombre: perfil.data.nombre, documento: docOculto(perfil.data.tipoDocumento, perfil.data.numeroDocumento), desde: mia?.fechaVinculacion });
    }).catch(() => vivo && setDueno({ nombre: sesion?.usuario?.nombre || "" }));
    return () => { vivo = false; };
  }, [r.estado, r.esMia, codigo, sesion]);

  const p = r.prenda;

  return (
    <Marco oscuro>
      <section className="wrap verificar-pagina">
        <p className="sobre">VERIFICACIÓN DE AUTENTICIDAD</p>
        <h1 className="titulo">{r.estado === "ok" ? "Prenda auténtica" : r.estado === "cargando" ? "Revisando el código…" : r.estado === "no-encontrada" ? "No reconocemos este código" : r.estado === "inactiva" ? "QR inactivo" : "No pudimos verificar"}</h1>
        {!(r.estado === "ok" && r.prenda) && <p className="codigo-grande">{codigo}</p>}

        {r.estado === "cargando" && <div className="ficha-carga" aria-busy="true"><i /><i /><i /></div>}

        {r.estado === "ok" && p && (
          <div className="vf-ficha">
            {/* como la ficha de ejemplo de la tienda: el QR y la prenda lado a lado, el código debajo */}
            <div className="vf-media">
              <div className="vf-pareja">
                <CodigoQR texto={`${window.location.origin}/verificar/${encodeURIComponent(codigo)}`} />
                <img className="vf-foto" src={fotoDe(producto?.slug, producto?.media)} alt={p.productoNombre} />
              </div>
              <p className="vf-codigo">{codigo}</p>
            </div>
            <div className="datos-ficha vf-datos">
              <h2>{p.productoNombre}</h2>
              {r.esMia && (
                <div className="vf-dueno">
                  <span className="vf-tuya">A TU NOMBRE</span>
                  <div className="vf-dueno-datos">
                    {dueno ? <b translate="no">{dueno.nombre}</b> : <span className="esperando-linea" aria-label="Cargando" />}
                    <small>
                      {dueno?.documento || (dueno && <Link to="/cuenta?ver=datos">Agrega tu documento en Mis datos</Link>)}
                      {dueno?.documento && dueno?.desde ? " · " : ""}
                      {dueno?.desde ? `Desde el ${fechaCorta(dueno.desde)}` : ""}
                    </small>
                  </div>
                </div>
              )}
              <dl>
                <dt>Pieza</dt><dd>N.º {String(p.numeroEdicion ?? "").padStart(2, "0")}{p.productoLimiteUnidades ? ` · edición de ${p.productoLimiteUnidades}` : ""}</dd>
                <dt>Colección</dt><dd>{p.coleccionNombre}</dd>
                {p.disenoNombre && !p.disenoNombre.includes(p.productoNombre) && <><dt>Diseño</dt><dd>{p.disenoNombre}</dd></>}
                <dt>Talla</dt><dd>{p.talla}{p.color ? ` · ${p.color}` : ""}</dd>
                <dt>Calidad</dt><dd>{p.estadoProduccion === "APROBADA" ? "Aprobada en control de calidad" : p.estadoProduccion}</dd>
                <dt>Estado</dt><dd>{COMERCIAL[p.estadoComercial] || p.estadoComercial}</dd>
                <dt>Escaneos</dt><dd>{p.cantidadEscaneos}{p.fechaCreacionQr ? ` · QR desde ${fechaCorta(p.fechaCreacionQr)}` : ""}</dd>
              </dl>
              {r.esMia && <Link className="vf-ir" to="/cuenta?ver=prendas">Verla en Mis prendas<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M5 12h14M13 6l6 6-6 6" /></svg></Link>}
              {r.registrada && !r.esMia && <Mensaje tipo="info" titulo="Ya tiene dueño">Esta prenda está registrada a nombre de quien la compró.</Mensaje>}
              {r.sePuedeVincular && (
                esCliente
                  ? <button className="btn claro" onClick={vincular} disabled={vinculo.estado === "cargando"} aria-busy={vinculo.estado === "cargando"}>{vinculo.estado === "cargando" ? "VINCULANDO…" : "VINCULAR A MI PERFIL"}</button>
                  : <Link className="btn claro" to={`/cuenta?volver=/verificar/${encodeURIComponent(codigo)}`}>{sesion ? "USA UNA CUENTA DE CLIENTE" : "INICIA SESIÓN PARA VINCULARLA"}</Link>
              )}
              {p.estadoComercial === "DISPONIBLE" && <p className="nota-ficha">Esta prenda todavía está a la venta: se puede vincular después de comprarla.</p>}
              {vinculo.texto && <Mensaje tipo={vinculo.estado === "ok" ? "ok" : "mal"}>{vinculo.texto}</Mensaje>}
            </div>
          </div>
        )}

        {(r.estado === "no-encontrada" || r.estado === "inactiva") && (
          <div className="ficha-mal">
            <p>{r.estado === "no-encontrada"
              ? "Puede ser una copia. El intento queda registrado para que Origin Crow lo revise. Si compraste esta prenda, escríbenos con una foto de la etiqueta."
              : "Este código fue desactivado. Si compraste esta prenda, escríbenos con una foto de la etiqueta."}</p>
            <Link className="btn claro" to="/#verificar">PROBAR OTRO CÓDIGO</Link>
          </div>
        )}
        {r.estado === "error" && <Mensaje tipo="mal" titulo="Sin conexión">{r.texto}</Mensaje>}
      </section>
    </Marco>
  );
}
