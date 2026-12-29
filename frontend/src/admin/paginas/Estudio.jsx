import { useEffect, useRef, useState } from "react";
import { useNavigate, useSearchParams } from "react-router-dom";
import marcado from "../../estudio/marcado.html?raw";
import cssEstudio from "../../estudio/estudio.css?inline";
import { iniciarEstudio } from "../../estudio/motor";
import { useEstilos } from "../../lib/estilos";
import { crear, leer, mensajeDeError, reemplazar, subirImagen } from "../api";

const LIBRERIAS = ["/estudio/lib/three.min.js", "/estudio/lib/OrbitControls.js", "/estudio/lib/GLTFLoader.js", "/estudio/lib/GLTFExporter.js"];
const FUENTES = "https://fonts.googleapis.com/css2?family=Archivo:wght@400;500;600;800;900&family=Cinzel:wght@400;600;700&family=Playfair+Display:ital,wght@1,600&family=UnifrakturMaguntia&display=swap";

let cargaLibrerias = null;
/** Three.js y sus complementos se cargan una sola vez, en orden. */
function cargarLibrerias() {
  if (!cargaLibrerias) {
    cargaLibrerias = LIBRERIAS.reduce((cadena, src) => cadena.then(() => new Promise((ok, mal) => {
      if (document.querySelector(`script[src="${src}"]`)) { ok(); return; }
      const s = document.createElement("script");
      s.src = src;
      s.onload = ok;
      s.onerror = () => mal(new Error("No se pudo cargar " + src));
      document.head.appendChild(s);
    })), Promise.resolve());
    if (!document.querySelector(`link[href="${FUENTES}"]`)) {
      const l = document.createElement("link");
      l.rel = "stylesheet";
      l.href = FUENTES;
      document.head.appendChild(l);
    }
  }
  return cargaLibrerias;
}

const COLORES = { "#141216": "Negro", "#2b2a2e": "Negro lavado", "#561322": "Vino", "#3c4030": "Oliva", "#c9b791": "Arena", "#ebe4d6": "Hueso", "#f5f4f1": "Blanco", "#8e8d91": "Gris" };

/** Estudio de diseño 3D a pantalla completa (como Blender), conectado al API. */
export default function Estudio() {
  useEstilos("css-estudio", cssEstudio);
  const contenedor = useRef(null);
  const navegar = useNavigate();
  const [params, setParams] = useSearchParams();
  const idDiseno = params.get("diseno");
  const nuevo = params.get("nuevo") === "1";
  const [estado, setEstado] = useState({ listo: false, error: "" });
  const sesionDatos = useRef(null);
  // al guardar por primera vez o abrir uno nuevo cambia la dirección, pero el estudio sigue abierto
  const saltar = useRef(false);

  useEffect(() => {
    if (saltar.current) { saltar.current = false; return undefined; }
    let vivo = true;
    setEstado({ listo: false, error: "" });
    Promise.all([
      cargarLibrerias(),
      leer("/api/collections"),
      idDiseno ? leer(`/api/designs/${idDiseno}`) : Promise.resolve(null),
    ]).then(([, colecciones, diseno]) => {
      if (!vivo) return;
      let datos = null;
      if (diseno) {
        if (!diseno.datos) throw new Error("Este diseño se cargó sin capas del estudio; no se puede abrir aquí.");
        datos = { ...JSON.parse(diseno.datos), idServidor: diseno.id, estado: diseno.estado, nombre: diseno.nombre, coleccionId: diseno.collectionId, prenda: diseno.prenda || "oversize" };
      }
      sesionDatos.current = { colecciones, datos };
      setEstado({ listo: true, error: "" });
    }).catch((e) => { if (vivo) setEstado({ listo: false, error: mensajeDeError(e, e.message) }); });
    return () => { vivo = false; };
  }, [idDiseno, nuevo]);

  useEffect(() => {
    if (!estado.listo) return undefined;
    const el = contenedor.current;
    const { colecciones, datos } = sesionDatos.current;
    el.innerHTML = marcado;
    let detener = () => {};
    try {
      detener = iniciarEstudio({
        colecciones: colecciones.map((c) => ({ id: c.id, nombre: c.nombre })),
        diseno: datos,
        nuevo,
        navegar,
        subirImagen,
        alNuevo: () => { if (window.location.search) { saltar.current = true; setParams({}, { replace: true }); } },
        guardar: async (d, miniatura) => {
          if (!d.coleccionId) throw new Error("Crea primero una colección (en Productos) para guardar diseños.");
          const { idServidor, estado: _est, miniatura: _m, ...resto } = d;
          const cuerpo = {
            nombre: (d.nombre || "Diseño sin título").slice(0, 100),
            descripcion: `${d.capas.length} capas · ${d.prenda}`,
            imagenUrl: miniatura,
            colorPrincipal: COLORES[d.tela?.color] || "Personalizado",
            collectionId: d.coleccionId,
            prenda: d.prenda,
            datos: JSON.stringify(resto),
          };
          try {
            const r = idServidor
              ? await reemplazar(`/api/designs/${idServidor}`, cuerpo)
              : await crear("/api/designs", { ...cuerpo, estado: "BORRADOR" });
            if (!idServidor) { saltar.current = true; setParams({ diseno: String(r.id) }, { replace: true }); }
            return r;
          } catch (e) {
            throw new Error(mensajeDeError(e, "No se pudo guardar el diseño"));
          }
        },
      });
    } catch (e) {
      console.error("No se pudo iniciar el estudio", e);
      el.innerHTML = '<div style="padding:40px;color:#ddd;font:15px Archivo,sans-serif">No se pudo abrir el estudio en este navegador. Prueba con Chrome o Edge actualizados.</div>';
    }
    return () => { detener(); el.innerHTML = ""; };
    // el diseño se lee al montar; cambiar el parámetro tras guardar no debe reiniciar el visor
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [estado.listo]);

  if (estado.error) {
    return (
      <div style={{ padding: 40, color: "#e5e5e5", font: "15px Archivo, sans-serif", background: "#1d1d1d", minHeight: "100vh" }}>
        <p>{estado.error}</p>
        <button style={{ padding: "8px 14px", borderRadius: 6, border: "1px solid #111", background: "#3d3d3d", color: "#fff", cursor: "pointer" }} onClick={() => navegar("/admin/disenos")}>Volver a Diseños</button>
      </div>
    );
  }
  return <div ref={contenedor} className="estudio-raiz" />;
}
