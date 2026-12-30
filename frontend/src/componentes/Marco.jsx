import { useEffect, useState } from "react";
import { createPortal } from "react-dom";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { leerCarrito } from "../lib/carrito";
import { useSesion } from "../contexto/SesionContext";
import { EMPRESA, SIC_URL, falta } from "../lib/empresa";

/** Encabezado negro de las páginas internas (cuenta, pago, pedido, verificar). */
export function Cabecera() {
  const { usuario } = useSesion();
  const [enBolsa, setEnBolsa] = useState(() => leerCarrito().length);
  const navegar = useNavigate();
  useLocation(); // vuelve a pintar al cambiar de página, para saber si hay a dónde regresar
  // React Router numera las páginas de esta visita: si es la primera, "Atrás" saldría del sitio y se oculta
  const hayAtras = (window.history.state?.idx ?? 0) > 0;

  useEffect(() => {
    const actualizar = () => setEnBolsa(leerCarrito().length);
    window.addEventListener("storage", actualizar);
    window.addEventListener("oc-carrito", actualizar);
    return () => {
      window.removeEventListener("storage", actualizar);
      window.removeEventListener("oc-carrito", actualizar);
    };
  }, []);

  return (
    <header className="cab-interna">
      <div className="wrap barra">
        <div className="cab-nav">
          {hayAtras && (
            <button type="button" className="volver-atras" onClick={() => navegar(-1)} aria-label="Volver a la página anterior" title="Atrás">
              <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M19 12H5M11 6l-6 6 6 6" /></svg>
              <span>ATRÁS</span>
            </button>
          )}
          <Link className="volver-tienda" to="/" aria-label="Ir a la tienda" title="Tienda">
            <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 9.5 5.5 4h13L20 9.5M4 9.5h16M4 9.5c0 1.5 1.2 2.5 2.7 2.5S9.3 11 9.3 9.5c0 1.5 1.2 2.5 2.7 2.5s2.7-1 2.7-2.5c0 1.5 1.2 2.5 2.6 2.5S20 11 20 9.5M5.5 12v8h13v-8M10 20v-4.5h4V20" /></svg>
            <span>TIENDA</span>
          </Link>
        </div>
        {/* el logo sube al inicio de esta misma página; para ir a la tienda está el botón TIENDA */}
        <a className="logo" href="#top" aria-label="Origin Crow, subir al inicio de la página"
          onClick={(e) => { e.preventDefault(); window.scrollTo({ top: 0, behavior: matchMedia("(prefers-reduced-motion: reduce)").matches ? "auto" : "smooth" }); }}>
          <span className="ave-logo"><img src="/img/cuervo-blanco.webp" alt="" width="35" height="38" /></span>
          <span className="palabra-logo"><img src="/img/letras-nuevo.webp" alt="" width="176" height="20" /></span>
        </a>
        <div className="iconos">
          <Link className="icono" to="/cuenta" aria-label={usuario ? `Mi cuenta (${usuario.nombre})` : "Iniciar sesión"}>
            <svg viewBox="0 0 24 24"><circle cx="12" cy="8" r="4" /><path d="M4 21c1.5-4 4.5-6 8-6s6.5 2 8 6" /></svg>
          </Link>
          <Link className="icono" to="/pagar" aria-label={`Bolsa de compras, ${enBolsa} prendas`}>
            <svg viewBox="0 0 24 24"><path d="M5 8h14l-1 13H6z" /><path d="M9 8V6a3 3 0 0 1 6 0v2" /></svg>
            <span className={"conteo-int" + (enBolsa ? " hay" : "")}>{enBolsa}</span>
          </Link>
        </div>
      </div>
    </header>
  );
}

/** Pie corto de las páginas internas. */
/** "Nombre · NIT · Dirección, ciudad" con lo que ya esté lleno en empresa.js. */
// eslint-disable-next-line react-refresh/only-export-components
export function lineaEmpresa() {
  const e = EMPRESA;
  const dir = falta(e.direccion) ? "" : `${e.direccion}${e.ciudad ? ", " + e.ciudad : ""}`;
  const partes = [falta(e.responsable) ? "" : e.responsable, falta(e.nit) ? "" : "NIT " + e.nit, dir].filter(Boolean);
  return partes.length ? partes.join(" · ") : "";
}

export function Pie() {
  return (
    <footer className="pie-interno">
      <div className="wrap">
        <img src="/img/letras-nuevo.webp" alt="Origin Crow" width="176" height="20" />
        <span>Hecha en Medellín · cada prenda con su QR</span>
        <nav className="pie-legal" aria-label="Legal">
          <Link to="/privacidad">Política de privacidad</Link>
          <Link to="/terminos">Términos y condiciones</Link>
          <Link to="/aviso-legal">Aviso legal</Link>
          <Link to="/uso-ia">Uso de IA</Link>
          <a href="#accesibilidad" data-a11y>Accesibilidad</a>
          <a href={SIC_URL} target="_blank" rel="noopener noreferrer">Superintendencia de Industria y Comercio</a>
        </nav>
        {lineaEmpresa() && <p className="pie-empresa claro">{lineaEmpresa()}</p>}
      </div>
    </footer>
  );
}

/** Página interna con encabezado, contenido y pie. */
export default function Marco({ children, oscuro = false }) {
  useEffect(() => { window.scrollTo(0, 0); }, []);
  return (
    <div className={"marco" + (oscuro ? " marco-oscuro" : "")}>
      <Cabecera />
      <main className="marco-cuerpo">{children}</main>
      <Pie />
    </div>
  );
}

/* Mensajes con el mismo estilo de los avisos de la tienda: tarjeta blanca con borde y sombra negra, cuadro negro
   con el ícono, título en mayúsculas resaltado con el color del tipo y el cuervo de fondo con sus detalles de color. */
const CUERVO_MSJ = { ok: "exito", mal: "error", aviso: "alerta", info: "alerta" };
const TITULO_MSJ = { ok: "Listo", mal: "Revisa esto", aviso: "Atención", info: "Para tener en cuenta" };
const ICONO_MSJ = {
  ok: <path d="m5 12.5 4.5 4.5L19 7.5" />,
  mal: <path d="M6 6l12 12M18 6 6 18" />,
  aviso: <path d="M12 5v9M12 18.5v.5" />,
  info: <path d="M12 11v7M12 6.5v.5" />,
};

/** Mensaje de estado dentro de una página (ok, mal, aviso, info). Sin título usa uno corto según el tipo. */
export function Mensaje({ tipo = "info", titulo, children }) {
  if (!titulo && !children) return null;
  const cuervo = CUERVO_MSJ[tipo] || "alerta";
  return (
    <div className={"msj-caja msj-" + tipo} role={tipo === "mal" ? "alert" : "status"}>
      <span className="msj-cuervo" aria-hidden="true">
        <img src={`/img/cuervo/cuervo-${cuervo}.webp`} alt="" />
        <img className="acento" src={`/img/cuervo/cuervo-${cuervo}-acento.webp`} alt="" />
      </span>
      <span className="msj-ico" aria-hidden="true"><svg viewBox="0 0 24 24">{ICONO_MSJ[tipo] || ICONO_MSJ.info}</svg></span>
      <div className="msj-txt">
        <b>{titulo || (children ? TITULO_MSJ[tipo] || TITULO_MSJ.info : "")}</b>
        {children && <p>{children}</p>}
      </div>
    </div>
  );
}

/**
 * El mismo mensaje, pero flotando abajo en el centro de la pantalla (como los avisos de la tienda),
 * para que se vea aunque el botón quede lejos. Se cierra solo o con la X.
 */
export function AvisoFlotante({ tipo = "ok", titulo, children, alCerrar, duracion = 4000 }) {
  useEffect(() => {
    if (!duracion) return undefined;
    const t = setTimeout(alCerrar, duracion);
    return () => clearTimeout(t);
  }, [alCerrar, duracion, children]);
  return createPortal(
    <div className="aviso-flotante">
      <Mensaje tipo={tipo} titulo={titulo}>{children}</Mensaje>
      <button type="button" className="aviso-cerrar" onClick={alCerrar} aria-label="Cerrar aviso">
        <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M6 6l12 12M18 6L6 18" /></svg>
      </button>
    </div>,
    document.body,
  );
}
