import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import apiClient from "../../api/apiClient";
import { leer } from "../api";
import { Cargando, Msj, Vacio, useDatos } from "../ui/ui";

/** Imagen del QR: el endpoint pide sesión del personal, así que se trae con el token y se muestra como blob. */
function ImagenQr({ token }) {
  const [src, setSrc] = useState(null);
  const [fallo, setFallo] = useState(false);
  useEffect(() => {
    let url = null, vivo = true;
    apiClient.get(`/api/qr-tokens/${encodeURIComponent(token)}/image`, { responseType: "blob" })
      .then((r) => { url = URL.createObjectURL(r.data); if (vivo) setSrc(url); })
      .catch(() => vivo && setFallo(true));
    return () => { vivo = false; if (url) URL.revokeObjectURL(url); };
  }, [token]);
  if (fallo) return <div className="vacio-qr">Sin imagen</div>;
  return src ? <img src={src} alt={`Código QR ${token}`} /> : <div className="vacio-qr esperando" aria-label="Cargando el QR" />;
}

/** Hoja de etiquetas QR de un lote, lista para imprimir y coser en cada prenda. */
export default function Etiquetas() {
  const { id } = useParams();
  const { datos, cargando, error } = useDatos(async () => {
    const lote = await leer(`/api/production-batches/${id}`);
    const [unidades, qrs, producto] = await Promise.all([
      leer(`/api/garment-units/production-batch/${id}`),
      leer("/api/qr-tokens"),
      leer(`/api/products/${lote.productId}`).catch(() => null),
    ]);
    const porPrenda = new Map(qrs.map((q) => [q.garmentUnitId, q]));
    const etiquetas = unidades
      .filter((u) => porPrenda.has(u.id))
      .sort((a, b) => a.numeroEdicion - b.numeroEdicion)
      .map((u) => ({ u, qr: porPrenda.get(u.id) }));
    return { lote, producto, etiquetas, sinQr: unidades.length - etiquetas.length };
  }, [id]);

  return (
    <>
      <div className="pag-cab no-imprimir">
        <div><h1>Etiquetas QR · lote #{id}</h1><p>{datos?.producto?.nombre || ""} · imprime en papel adhesivo o tela para etiquetas. Cada código es único.</p></div>
        <div className="acc"><Link className="b" to="/admin/produccion">Volver</Link><button className="b azul" onClick={() => window.print()} disabled={!datos?.etiquetas.length}>Imprimir</button></div>
      </div>
      {error && <Msj tipo="mal">{error}</Msj>}
      {cargando && !datos && <Cargando />}
      {datos?.sinQr > 0 && <div className="no-imprimir"><Msj tipo="aviso">{datos.sinQr} prendas del lote todavía no tienen QR (se generan después del control de calidad).</Msj></div>}
      {datos && !datos.etiquetas.length && <Vacio titulo="Sin etiquetas">Genera los QR del lote en Producción.</Vacio>}
      <div className="etiquetas">
        {datos?.etiquetas.map(({ u, qr }) => (
          <div key={u.id} className="etiqueta-qr">
            <ImagenQr token={qr.token} />
            <b>{qr.token}</b>
            <small>{datos.producto?.nombre} · {u.talla}</small>
            <small>Pieza N.º {String(u.numeroEdicion).padStart(2, "0")} de la colección</small>
          </div>
        ))}
      </div>
    </>
  );
}
