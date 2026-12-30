import { useEffect, useMemo, useState } from "react";
import { useSearchParams } from "react-router-dom";
import { useSesion } from "../../contexto/SesionContext";
import { CATEGORIAS, cambiar, crear, leer, mensajeDeError, puede, subirImagen } from "../api";
import { Cargando, Chip, Lateral, Msj, Vacio, pesos, useAvisos, useDatos } from "../ui/ui";
import { fotoDe, rutaFoto } from "../../api/tienda";

const slugDe = (t) => t.normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLowerCase().replace(/[^a-z0-9]+/g, "-").replace(/^-|-$/g, "").slice(0, 60);
const leerMedia = (t) => { try { const m = JSON.parse(t || "{}"); return m && typeof m === "object" ? m : {}; } catch { return {}; } };

/** Editor de un producto: precio, descuento, sello, fotos, destacado y estado. */
function Editor({ producto, alCerrar, alGuardar }) {
  const avisar = useAvisos();
  const media = leerMedia(producto.media);
  const [f, setF] = useState({
    precio: Number(producto.precio),
    precioAnterior: producto.precioAnterior ? Number(producto.precioAnterior) : "",
    sello: producto.sello || "",
    selloTipo: producto.selloTipo || "",
    destacado: !!producto.destacado,
    orden: producto.orden ?? "",
    estado: producto.estado || "ACTIVO",
    fotos: Array.isArray(media.fotos) ? media.fotos : [],
  });
  const [error, setError] = useState("");
  const [guardando, setGuardando] = useState(false);
  const [subiendo, setSubiendo] = useState(false);
  const set = (k) => (e) => setF({ ...f, [k]: e.target.type === "checkbox" ? e.target.checked : e.target.value });

  const subir = async (e) => {
    const archivos = [...e.target.files];
    e.target.value = "";
    setSubiendo(true);
    try {
      const urls = [];
      for (const a of archivos) urls.push(await subirImagen(a));
      setF((x) => ({ ...x, fotos: [...x.fotos, ...urls] }));
    } catch (err) {
      avisar(mensajeDeError(err, err.message), "mal");
    } finally {
      setSubiendo(false);
    }
  };
  const mover = (i, d) => setF((x) => { const l = [...x.fotos]; const j = i + d; if (j < 0 || j >= l.length) return x; [l[i], l[j]] = [l[j], l[i]]; return { ...x, fotos: l }; });

  const guardar = async () => {
    setError("");
    const precio = Number(f.precio), antes = f.precioAnterior === "" ? null : Number(f.precioAnterior);
    if (!(precio > 0)) { setError("El precio debe ser mayor que cero."); return; }
    if (antes != null && antes <= precio) { setError("El precio anterior debe ser mayor que el precio actual (si no hay descuento, déjalo vacío)."); return; }
    setGuardando(true);
    try {
      const r = await cambiar(`/api/products/${producto.id}`, {
        precio,
        precioAnterior: antes,
        quitarDescuento: antes == null,
        sello: f.sello.trim(),
        selloTipo: f.sello.trim() ? f.selloTipo : "",
        destacado: f.destacado,
        orden: f.orden === "" ? null : Number(f.orden),
        estado: f.estado,
        media: JSON.stringify({ ...media, fotos: f.fotos }),
      });
      avisar(`${r.nombre} actualizado`, "ok");
      alGuardar(r);
    } catch (err) {
      setError(mensajeDeError(err));
    } finally {
      setGuardando(false);
    }
  };

  const desc = f.precioAnterior && Number(f.precioAnterior) > Number(f.precio) ? Math.round((1 - Number(f.precio) / Number(f.precioAnterior)) * 100) : 0;
  return (
    <Lateral titulo={producto.nombre} alCerrar={alCerrar} pie={<><button className="b" onClick={alCerrar}>Cancelar</button><button className="b azul" onClick={guardar} disabled={guardando || subiendo} aria-busy={guardando}>{guardando ? "Guardando…" : "Guardar cambios"}</button></>}>
      <p className="nota" style={{ marginTop: 0 }}>{producto.categoria} · {producto.collectionNombre} · /prenda/{producto.slug}</p>
      <div className="rejilla-campos">
        <label className="campo"><span>Precio</span><input type="number" min="1" step="100" value={f.precio} onChange={set("precio")} /></label>
        <label className="campo"><span>Precio anterior</span><input type="number" min="0" step="100" value={f.precioAnterior} onChange={set("precioAnterior")} placeholder="Sin descuento" /><small>{desc ? `${desc}% de descuento` : "Vacío = sin descuento"}</small></label>
        <label className="campo"><span>Sello</span><input value={f.sello} maxLength="40" onChange={set("sello")} placeholder="Nuevo, Más vendida, 15% OFF…" /></label>
        <label className="campo"><span>Color del sello</span><select value={f.selloTipo} onChange={set("selloTipo")}><option value="">Negro</option><option value="oro">Oro</option><option value="rojo">Rojo</option></select></label>
        <label className="campo"><span>Orden en la tienda</span><input type="number" min="0" value={f.orden} onChange={set("orden")} placeholder="Automático" /></label>
        <label className="campo"><span>Estado</span><select value={f.estado} onChange={set("estado")}><option value="ACTIVO">Activo (se vende)</option><option value="INACTIVO">Inactivo (oculto)</option></select></label>
      </div>
      <label className="check"><input type="checkbox" checked={f.destacado} onChange={set("destacado")} /> Destacado en “lo nuevo”</label>
      <div className="caja" style={{ marginTop: 6 }}>
        <h2>Fotos ({f.fotos.length})</h2>
        <p className="nota" style={{ marginTop: -6 }}>La primera es la foto principal. Sin fotos propias, la tienda usa las del catálogo.</p>
        <div className="galeria" style={{ gridTemplateColumns: "repeat(auto-fill,minmax(110px,1fr))", gap: 8 }}>
          {f.fotos.map((foto, i) => (
            <div key={foto + i} className="ficha">
              <div className="img"><img src={rutaFoto(foto)} alt="" /></div>
              <div className="acc" style={{ padding: 6, gap: 4 }}>
                <button className="b chico" onClick={() => mover(i, -1)} disabled={i === 0} aria-label="Mover antes">Antes</button>
                <button className="b peligro chico" onClick={() => setF((x) => ({ ...x, fotos: x.fotos.filter((_, k) => k !== i) }))} aria-label="Quitar foto">Quitar</button>
              </div>
            </div>
          ))}
        </div>
        <label className="b" style={{ marginTop: 10 }}>
          {subiendo ? "Subiendo…" : "Subir fotos"}
          <input type="file" accept="image/png,image/jpeg,image/webp" multiple hidden onChange={subir} />
        </label>
      </div>
      {error && <Msj tipo="mal">{error}</Msj>}
    </Lateral>
  );
}

/** Crear un producto de la tienda a partir de un diseño aprobado. */
function Nuevo({ disenos, colecciones, inicial, alCerrar, alCrear }) {
  const avisar = useAvisos();
  const aprobados = disenos.filter((d) => d.estado === "APROBADO" || d.estado === "ACTIVO");
  const base = aprobados.find((d) => String(d.id) === String(inicial)) || aprobados[0];
  const [f, setF] = useState({
    designId: base?.id || "", nombre: base ? base.nombre : "", categoria: "Camisetas", precio: 149900, precioAnterior: "",
    limiteUnidades: 100, descripcion: "", slug: base ? slugDe(base.nombre) : "", slugTocado: false,
  });
  const [error, setError] = useState("");
  const [guardando, setGuardando] = useState(false);
  const diseno = aprobados.find((d) => String(d.id) === String(f.designId));
  const coleccion = colecciones.find((c) => c.id === diseno?.collectionId);

  const set = (k) => (e) => {
    const v = e.target.value;
    setF((x) => {
      const n = { ...x, [k]: v };
      if (k === "nombre" && !x.slugTocado) n.slug = slugDe(v);
      if (k === "slug") n.slugTocado = true;
      if (k === "designId") { const d = aprobados.find((z) => String(z.id) === v); if (d && !x.nombre) n.nombre = d.nombre; if (d && !x.slugTocado) n.slug = slugDe(n.nombre); }
      return n;
    });
  };

  const guardar = async () => {
    setError("");
    if (!diseno) { setError("Elige un diseño aprobado."); return; }
    if (f.nombre.trim().length < 3) { setError("Escribe el nombre del producto."); return; }
    if (!/^[a-z0-9]+(-[a-z0-9]+)*$/.test(f.slug)) { setError("La dirección solo puede tener minúsculas, números y guiones."); return; }
    if (!(Number(f.precio) > 0)) { setError("El precio debe ser mayor que cero."); return; }
    if (f.precioAnterior !== "" && Number(f.precioAnterior) <= Number(f.precio)) { setError("El precio anterior debe ser mayor que el precio."); return; }
    if (coleccion?.limiteUnidades && Number(f.limiteUnidades) > coleccion.limiteUnidades) { setError(`La colección permite máximo ${coleccion.limiteUnidades} unidades por producto.`); return; }
    setGuardando(true);
    try {
      const r = await crear("/api/products", {
        nombre: f.nombre.trim(), descripcion: f.descripcion.trim() || null, categoria: f.categoria, precio: Number(f.precio),
        precioAnterior: f.precioAnterior === "" ? null : Number(f.precioAnterior), limiteUnidades: Number(f.limiteUnidades),
        collectionId: diseno.collectionId, designId: diseno.id, slug: f.slug,
        media: diseno.imagenUrl ? JSON.stringify({ fotos: [diseno.imagenUrl] }) : null, sello: "Nuevo", destacado: true,
      });
      avisar(`${r.nombre} creado. Ahora crea un lote de producción para tener prendas.`, "ok");
      alCrear(r);
    } catch (err) {
      setError(mensajeDeError(err));
    } finally {
      setGuardando(false);
    }
  };

  return (
    <Lateral titulo="Nuevo producto" alCerrar={alCerrar} pie={<><button className="b" onClick={alCerrar}>Cancelar</button><button className="b azul" onClick={guardar} disabled={guardando || !aprobados.length} aria-busy={guardando}>{guardando ? "Creando…" : "Crear producto"}</button></>}>
      {!aprobados.length && <Msj tipo="aviso" titulo="No hay diseños aprobados">Aprueba un diseño en Diseños para poder venderlo.</Msj>}
      <label className="campo"><span>Diseño</span><select value={f.designId} onChange={set("designId")}>{aprobados.map((d) => <option key={d.id} value={d.id}>{d.nombre} · {d.collectionNombre}</option>)}</select></label>
      {diseno?.imagenUrl && <img src={rutaFoto(diseno.imagenUrl)} alt="" style={{ width: 120, borderRadius: 6, marginBottom: 12 }} />}
      <label className="campo"><span>Nombre en la tienda</span><input value={f.nombre} maxLength="100" onChange={set("nombre")} /></label>
      <label className="campo"><span>Dirección</span><input value={f.slug} maxLength="60" onChange={set("slug")} /><small>origincrow.co/prenda/{f.slug || "…"}</small></label>
      <div className="rejilla-campos">
        <label className="campo"><span>Categoría</span><select value={f.categoria} onChange={set("categoria")}>{CATEGORIAS.map((c) => <option key={c}>{c}</option>)}</select></label>
        <label className="campo"><span>Precio</span><input type="number" min="1" step="100" value={f.precio} onChange={set("precio")} /></label>
        <label className="campo"><span>Precio anterior</span><input type="number" min="0" step="100" value={f.precioAnterior} onChange={set("precioAnterior")} placeholder="Sin descuento" /></label>
        <label className="campo"><span>Unidades máximas</span><input type="number" min="1" value={f.limiteUnidades} onChange={set("limiteUnidades")} /><small>{coleccion?.limiteUnidades ? `Colección: hasta ${coleccion.limiteUnidades}` : ""}</small></label>
      </div>
      <label className="campo"><span>Descripción</span><textarea rows="3" maxLength="255" value={f.descripcion} onChange={set("descripcion")} placeholder="Lo que se ve en la página de la prenda" /></label>
      {error && <Msj tipo="mal">{error}</Msj>}
    </Lateral>
  );
}

function NuevaColeccion({ alCerrar, alCrear }) {
  const avisar = useAvisos();
  const [f, setF] = useState({ nombre: "", descripcion: "", limiteUnidades: 500 });
  const [error, setError] = useState("");
  const guardar = async () => {
    if (f.nombre.trim().length < 3) { setError("Escribe el nombre de la colección."); return; }
    try {
      const r = await crear("/api/collections", { nombre: f.nombre.trim(), descripcion: f.descripcion.trim() || null, limiteUnidades: Number(f.limiteUnidades), fechaLanzamiento: new Date().toISOString().slice(0, 19) });
      avisar(`Colección ${r.nombre} creada`, "ok");
      alCrear(r);
    } catch (e) { setError(mensajeDeError(e)); }
  };
  return (
    <Lateral titulo="Nueva colección" alCerrar={alCerrar} pie={<><button className="b" onClick={alCerrar}>Cancelar</button><button className="b azul" onClick={guardar}>Crear colección</button></>}>
      <label className="campo"><span>Nombre</span><input value={f.nombre} maxLength="80" onChange={(e) => setF({ ...f, nombre: e.target.value })} /></label>
      <label className="campo"><span>Descripción</span><input value={f.descripcion} maxLength="255" onChange={(e) => setF({ ...f, descripcion: e.target.value })} /></label>
      <label className="campo"><span>Unidades máximas de la colección</span><input type="number" min="1" value={f.limiteUnidades} onChange={(e) => setF({ ...f, limiteUnidades: e.target.value })} /></label>
      {error && <Msj tipo="mal">{error}</Msj>}
    </Lateral>
  );
}

/** Productos de la tienda con su stock, precio y estado. */
export default function Productos() {
  const { usuario } = useSesion();
  const editable = puede(usuario, "editarProductos");
  const [params, setParams] = useSearchParams();
  const [editando, setEditando] = useState(null);
  const [coleccionNueva, setColeccionNueva] = useState(false);
  const [busqueda, setBusqueda] = useState("");
  const [filtro, setFiltro] = useState("ACTIVO");
  const { datos, cargando, error, recargar, setDatos } = useDatos(async () => {
    const [productos, stock, colecciones, disenos] = await Promise.all([
      leer("/api/products"),
      leer("/api/public/stock"),
      leer("/api/collections"),
      leer("/api/designs").catch(() => []),
    ]);
    return { productos, stock: new Map(stock.map((s) => [s.productId, s])), colecciones, disenos };
  });
  const nuevo = params.get("nuevo");
  useEffect(() => { if (nuevo && !editable) setParams({}, { replace: true }); }, [nuevo, editable, setParams]);

  const lista = useMemo(() => (datos?.productos || [])
    .filter((p) => !filtro || p.estado === filtro)
    .filter((p) => !busqueda || `${p.nombre} ${p.categoria} ${p.collectionNombre} ${p.slug}`.toLowerCase().includes(busqueda.toLowerCase()))
    .sort((a, b) => (a.orden ?? 999) - (b.orden ?? 999) || a.nombre.localeCompare(b.nombre)), [datos, filtro, busqueda]);

  return (
    <>
      <div className="pag-cab">
        <div><h1>Productos</h1><p>Lo que se vende en la tienda. El stock son las prendas numeradas disponibles en bodega o tienda online.</p></div>
        {editable && <div className="acc"><button className="b" onClick={() => setColeccionNueva(true)}>Nueva colección</button><button className="b oro" onClick={() => setParams({ nuevo: "1" })}>Nuevo producto</button></div>}
      </div>
      <div className="filtros">
        <input className="in" type="search" placeholder="Buscar producto…" value={busqueda} onChange={(e) => setBusqueda(e.target.value)} aria-label="Buscar producto" />
        <div className="seg" role="group" aria-label="Estado">
          {[["ACTIVO", "Activos"], ["INACTIVO", "Inactivos"], ["", "Todos"]].map(([v, t]) => <button key={v} aria-pressed={filtro === v} onClick={() => setFiltro(v)}>{t}</button>)}
        </div>
      </div>
      {error && <Msj tipo="mal">{error}</Msj>}
      {cargando && !datos && <Cargando />}
      {datos && !lista.length && <Vacio titulo="Sin productos">{editable ? "Crea uno desde un diseño aprobado." : "No hay productos con ese filtro."}</Vacio>}
      {datos && lista.length > 0 && (
        <div className="tabla-caja">
          <table className="tabla">
            <thead><tr><th></th><th>Producto</th><th>Colección</th><th className="num">Precio</th><th>Sello</th><th className="num">Stock</th><th>Estado</th></tr></thead>
            <tbody>
              {lista.map((p) => {
                const s = datos.stock.get(p.id);
                return (
                  <tr key={p.id} className={editable ? "clic" : ""} onClick={() => editable && setEditando(p)} tabIndex={editable ? 0 : undefined} onKeyDown={(e) => { if (editable && e.key === "Enter") setEditando(p); }}>
                    <td><img className="mini" src={fotoDe(p.slug, p.media)} alt="" loading="lazy" /></td>
                    <td><b>{p.nombre}</b><br /><small className="nota">{p.categoria}{p.destacado ? " · destacado" : ""}</small></td>
                    <td>{p.collectionNombre}</td>
                    <td className="num">{p.precioAnterior ? <><s className="nota">{pesos(p.precioAnterior)}</s><br /></> : null}{pesos(p.precio)}</td>
                    <td>{p.sello ? <span className={"chip " + (p.selloTipo === "rojo" ? "mal" : p.selloTipo === "oro" ? "oro" : "")}>{p.sello}</span> : ""}</td>
                    <td className="num"><b>{s?.disponibles || 0}</b><br /><small className="nota">{(s?.tallas || []).map((t) => `${t.talla} ${t.disponibles}`).join(" · ")}</small></td>
                    <td><Chip estado={p.estado} /></td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
      {editando && <Editor producto={editando} alCerrar={() => setEditando(null)} alGuardar={(r) => { setDatos((d) => ({ ...d, productos: d.productos.map((p) => (p.id === r.id ? r : p)) })); setEditando(null); }} />}
      {nuevo && editable && datos && <Nuevo disenos={datos.disenos} colecciones={datos.colecciones} inicial={nuevo} alCerrar={() => setParams({})} alCrear={() => { setParams({}); recargar(); }} />}
      {coleccionNueva && <NuevaColeccion alCerrar={() => setColeccionNueva(false)} alCrear={() => { setColeccionNueva(false); recargar(); }} />}
    </>
  );
}
