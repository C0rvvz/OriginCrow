import { useMemo, useState } from "react";
import { Link, useNavigate, useSearchParams } from "react-router-dom";
import { useSesion } from "../../contexto/SesionContext";
import { borrar, cambiar, crear, leer, mensajeDeError, puede } from "../api";
import { Cargando, Chip, Confirmar, Msj, Vacio, fecha, useAvisos, useDatos } from "../ui/ui";
import { rutaFoto } from "../../api/tienda";

const FILTROS = [["", "Todos"], ["BORRADOR", "Borradores"], ["EN_REVISION", "En revisión"], ["APROBADO", "Aprobados"], ["ARCHIVADO", "Archivados"]];
const PRENDA = { oversize: "Oversize", regular: "Regular", crop: "Crop" };

/** Biblioteca de diseños guardados en el servidor. */
export default function Disenos() {
  const { usuario } = useSesion();
  const avisar = useAvisos();
  const navegar = useNavigate();
  const [params, setParams] = useSearchParams();
  const filtro = params.get("estado") || "";
  const [confirmar, setConfirmar] = useState(null);
  const [ocupado, setOcupado] = useState(null);
  const { datos, cargando, error, recargar } = useDatos(() => leer("/api/designs"));

  const lista = useMemo(() => (datos || [])
    .filter((d) => !filtro || d.estado === filtro || (filtro === "APROBADO" && d.estado === "ACTIVO"))
    .sort((a, b) => String(b.fechaActualizacion || b.fechaCreacion).localeCompare(String(a.fechaActualizacion || a.fechaCreacion))), [datos, filtro]);
  const cuenta = (e) => (datos || []).filter((d) => !e || d.estado === e || (e === "APROBADO" && d.estado === "ACTIVO")).length;

  const accion = async (d, tipo) => {
    setOcupado(d.id + tipo);
    try {
      if (tipo === "revision") { await cambiar(`/api/designs/${d.id}/estado`, { estado: "EN_REVISION" }); avisar(`“${d.nombre}” quedó en revisión`, "ok"); }
      if (tipo === "aprobar") { await cambiar(`/api/designs/${d.id}/estado`, { estado: "APROBADO" }); avisar(`“${d.nombre}” aprobado: ya se puede producir`, "ok"); }
      if (tipo === "borrador") { await cambiar(`/api/designs/${d.id}/estado`, { estado: "BORRADOR" }); avisar(`“${d.nombre}” volvió a borrador`); }
      if (tipo === "archivar") { await cambiar(`/api/designs/${d.id}/estado`, { estado: "ARCHIVADO" }); avisar(`“${d.nombre}” archivado`); }
      if (tipo === "duplicar") {
        const copia = await crear("/api/designs", {
          nombre: `${d.nombre} (copia)`.slice(0, 100), descripcion: d.descripcion, imagenUrl: d.imagenUrl, colorPrincipal: d.colorPrincipal,
          collectionId: d.collectionId, prenda: d.prenda, datos: d.datos, estado: "BORRADOR",
        });
        avisar("Copia creada", "ok");
        navegar(`/admin/estudio?diseno=${copia.id}`);
        return;
      }
      if (tipo === "eliminar") { await borrar(`/api/designs/${d.id}`); avisar("Diseño eliminado"); }
      await recargar();
    } catch (e) {
      avisar(mensajeDeError(e), "mal");
    } finally {
      setOcupado(null);
    }
  };

  return (
    <>
      <div className="pag-cab">
        <div><h1>Diseños</h1><p>Guardados en el servidor. Pasan de borrador a revisión y el administrador los aprueba para producir.</p></div>
        <div className="acc"><Link className="b oro" to="/admin/estudio?nuevo=1">Nuevo diseño</Link></div>
      </div>
      <div className="filtros">
        <div className="seg" role="group" aria-label="Filtrar por estado">
          {FILTROS.map(([v, t]) => (
            <button key={v} aria-pressed={filtro === v} onClick={() => setParams(v ? { estado: v } : {}, { replace: true })}>{t}<span className="n">{cuenta(v)}</span></button>
          ))}
        </div>
      </div>
      {error && <Msj tipo="mal">{error}</Msj>}
      {cargando && !datos && <Cargando />}
      {datos && !lista.length && <Vacio titulo="No hay diseños aquí">Crea uno en el estudio y guárdalo.</Vacio>}
      <div className="galeria">
        {lista.map((d) => {
          const aprobado = d.estado === "APROBADO" || d.estado === "ACTIVO";
          const espera = (t) => ocupado === d.id + t;
          return (
            <article key={d.id} className="ficha">
              <div className="img">
                {d.imagenUrl ? <img src={rutaFoto(d.imagenUrl)} alt="" loading="lazy" /> : null}
                <Chip estado={d.estado} />
              </div>
              <div className="info">
                <div><b>{d.nombre}</b><br /><small>{d.collectionNombre}{d.prenda ? ` · ${PRENDA[d.prenda] || d.prenda}` : ""} · {fecha(d.fechaActualizacion)}</small></div>
                {d.productos > 0 && <small>{d.productos} {d.productos === 1 ? "producto" : "productos"} en la tienda</small>}
                <div className="acc">
                  {d.datos ? <Link className="b azul chico" to={`/admin/estudio?diseno=${d.id}`}>Abrir</Link> : <small>Sin capas del estudio</small>}
                  {d.estado === "BORRADOR" && <button className="b chico" disabled={espera("revision")} onClick={() => accion(d, "revision")}>A revisión</button>}
                  {d.estado === "EN_REVISION" && puede(usuario, "aprobarDiseno") && <button className="b ok chico" disabled={espera("aprobar")} onClick={() => accion(d, "aprobar")}>Aprobar</button>}
                  {d.estado === "EN_REVISION" && <button className="b chico" disabled={espera("borrador")} onClick={() => accion(d, "borrador")}>Devolver</button>}
                  {aprobado && puede(usuario, "editarProductos") && <Link className="b oro chico" to={`/admin/productos?nuevo=${d.id}`}>Crear producto</Link>}
                  {d.datos && <button className="b chico" disabled={espera("duplicar")} onClick={() => accion(d, "duplicar")}>Duplicar</button>}
                  {d.estado !== "ARCHIVADO" && d.productos > 0 && <button className="b chico" onClick={() => setConfirmar({ d, tipo: "archivar" })}>Archivar</button>}
                  {d.estado === "ARCHIVADO" && <button className="b chico" onClick={() => accion(d, "borrador")}>Restaurar</button>}
                  {!d.productos && <button className="b peligro chico" onClick={() => setConfirmar({ d, tipo: "eliminar" })}>Eliminar</button>}
                </div>
              </div>
            </article>
          );
        })}
      </div>
      {confirmar && (
        <Confirmar
          titulo={confirmar.tipo === "eliminar" ? "Eliminar diseño" : "Archivar diseño"}
          texto={confirmar.tipo === "eliminar" ? `“${confirmar.d.nombre}” se borrará del servidor. No se puede deshacer.` : `“${confirmar.d.nombre}” deja de aparecer para producir. Sus productos deben estar inactivos.`}
          etiqueta={confirmar.tipo === "eliminar" ? "Eliminar" : "Archivar"}
          peligro={confirmar.tipo === "eliminar"}
          alCerrar={() => setConfirmar(null)}
          alAceptar={() => { const c = confirmar; setConfirmar(null); accion(c.d, c.tipo); }}
        />
      )}
    </>
  );
}
