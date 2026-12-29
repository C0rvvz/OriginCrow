import { useEffect, useRef, useState } from "react";
import { entrarConFacebook, pintarGoogle } from "../lib/social";
import { useNavigate, useParams } from "react-router-dom";
import marcado from "../tienda/marcado.html?raw";
import { iniciarTienda } from "../tienda/motor";
import { apartarUnidad, cargarCatalogo, rutaFoto, verificarQr } from "../api/tienda";
import { guardarCarrito, leerCarrito } from "../lib/carrito";
import { leerSesion } from "../lib/sesion";
import { EMPRESA, falta, whatsappVisible } from "../lib/empresa";
import { lineaEmpresa } from "../componentes/Marco";
import { ponerSeo, productoLd } from "../lib/seo";

/**
 * Cruza la bolsa guardada con el stock real: descuenta de cada talla las prendas que ya
 * están en la bolsa y quita las que se vendieron mientras tanto.
 */
function reconciliarBolsa(productos) {
  const porId = new Map(productos.map((p) => [p.id, p]));
  const quitadas = [];
  const bolsa = leerCarrito().filter((item) => {
    const p = porId.get(item.id);
    if (!p || !p.unidades) { quitadas.push(item); return false; }
    const libres = p.unidades[item.talla] || [];
    if (!item.unidad || !libres.some((u) => u.id === item.unidad)) { quitadas.push(item); return false; }
    p.tallas[item.talla] = Math.max(0, (p.tallas[item.talla] || 0) - 1);
    return true;
  });
  guardarCarrito(bolsa);
  return quitadas;
}

/** Llena la columna "Contacto" del pie con los datos de lib/empresa.js; los que estén vacíos no se muestran. */
function pintarContacto(raiz) {
  const ul = raiz.querySelector("#pieContacto");
  if (!ul) return;
  const e = EMPRESA, esc = (t) => String(t).replace(/[&<>"]/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;" })[c]);
  const filas = [`<li><b>${esc(e.nombreComercial)}</b></li>`];
  if (!falta(e.nit)) filas.push(`<li><small>NIT</small>${esc(e.nit)}</li>`);
  if (!falta(e.whatsapp)) filas.push(`<li><small>WhatsApp</small><a href="https://wa.me/${esc(String(e.whatsapp).replace(/\D/g, ""))}" target="_blank" rel="noopener noreferrer">${esc(whatsappVisible(e.whatsapp))}</a></li>`);
  if (!falta(e.telefono)) filas.push(`<li><small>Teléfono</small><a href="tel:${esc(String(e.telefono).replace(/[^\d+]/g, ""))}">${esc(e.telefono)}</a></li>`);
  filas.push(`<li><small>Dirección</small>${esc(falta(e.direccion) ? e.ciudad : `${e.direccion}, ${e.ciudad}`)}</li>`);
  if (!falta(e.correo)) filas.push(`<li><small>Correo</small><a href="mailto:${esc(e.correo)}">${esc(e.correo)}</a></li>`);
  ul.innerHTML = filas.join("");
}

export default function Tienda() {
  const contenedor = useRef(null);
  const navegar = useNavigate();
  const { slug } = useParams();
  const [catalogo, setCatalogo] = useState(null);

  useEffect(() => {
    let vivo = true;
    cargarCatalogo().then((r) => { if (vivo) setCatalogo(r); });
    return () => { vivo = false; };
  }, []);

  // Lo que Google lee: la portada o la prenda abierta por dirección (/prenda/...)
  useEffect(() => {
    if (!catalogo) return;
    const p = slug && catalogo.productos.find((x) => x.id === slug);
    if (p) {
      const url = location.origin + "/prenda/" + encodeURIComponent(p.id);
      const img = location.origin + rutaFoto((p.colgada ? "n/" + p.colgada : p.fotos?.[0]) || "n/" + p.id + "-frente");
      const nombre = String(p.nombre).replace(/<[^>]*>/g, "");
      ponerSeo({ descripcion: `${nombre} de Origin Crow por $${Number(p.precio).toLocaleString("es-CO")}. Prenda única, numerada y con QR para verificar que es original.`, ruta: "/prenda/" + encodeURIComponent(p.id), imagen: img, jsonLd: productoLd(p, url, img) });
    } else {
      ponerSeo({ descripcion: "Origin Crow: streetwear de edición limitada hecho en Medellín. Camisetas, hoodies, chaquetas, gorras y buckets numerados, cada uno con un QR único para verificar que es original.", ruta: "/", imagen: "/og-origin-crow.jpg", jsonLd: null });
    }
  }, [catalogo, slug]);

  useEffect(() => {
    if (!catalogo) return undefined;
    const el = contenedor.current;
    const quitadas = catalogo.enVivo ? reconciliarBolsa(catalogo.productos) : [];

    el.innerHTML = marcado;
    let limpiar = () => {};
    try {
      limpiar = iniciarTienda({
      productos: catalogo.productos,
      enVivo: catalogo.enVivo,
      navegar,
      apartarUnidad,
      verificarQr: (codigo) => verificarQr(codigo, leerSesion()?.usuario?.rol === "CLIENTE"),
      abrirPrenda: slug,
      cuenta: {
        haySesion: () => !!leerSesion(),
        ir: (ruta) => navegar(ruta),
        google: (caja, manejo) => pintarGoogle(caja, manejo),
        facebook: () => entrarConFacebook(),
      },
      });
      pintarContacto(el);
      const pe = el.querySelector("#pieEmpresa");
      if (pe && lineaEmpresa()) { pe.textContent = lineaEmpresa(); pe.hidden = false; }
    } catch (error) {
      // Si algo del motor falla, se muestra un aviso en vez de una página en blanco
      console.error("No se pudo iniciar la tienda", error);
      el.innerHTML = '<div class="tienda-error"><img src="/img/cuervo-negro.webp" alt="" width="60" height="64"><b>Se nos descosió algo</b><p>No pudimos mostrar la tienda. Recarga la página en un momento.</p><button class="btn negro" type="button">RECARGAR</button></div>';
      el.querySelector(".tienda-error button").addEventListener("click", () => location.reload());
    }

    const avisos = [];
    if (quitadas.length) {
      avisos.push(setTimeout(() => window.dispatchEvent(new CustomEvent("oc-aviso", {
        detail: { titulo: "Revisamos tu bolsa", texto: `${quitadas.length === 1 ? "Una prenda ya no está disponible" : quitadas.length + " prendas ya no están disponibles"} y la quitamos.` },
      })), 1200));
    }
    if (!catalogo.enVivo) {
      avisos.push(setTimeout(() => window.dispatchEvent(new CustomEvent("oc-aviso", {
        detail: {
          titulo: "Vista previa",
          texto: catalogo.motivo === "vacio"
            ? "La tienda aún no tiene prendas cargadas. Corre el cargador del catálogo."
            : "No pudimos conectar con la tienda; ves el catálogo sin compras.",
        },
      })), 1500));
    }

    return () => {
      avisos.forEach(clearTimeout);
      limpiar();
      // si el chat del celular dejó la página congelada, se suelta al salir de la tienda
      Object.assign(document.body.style, { position: "", top: "", left: "", right: "", width: "" });
      el.innerHTML = "";
    };
    // slug solo se usa al montar: abrir otra prenda no debe reiniciar la tienda
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [catalogo, navegar]);

  return <div ref={contenedor} className="tienda-raiz" />;
}
