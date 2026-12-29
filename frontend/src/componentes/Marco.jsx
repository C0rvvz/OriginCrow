import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { leerCarrito } from "../lib/carrito";
import { useSesion } from "../contexto/SesionContext";
import { EMPRESA, SIC_URL, falta } from "../lib/empresa";

/** Encabezado negro de las páginas internas (cuenta, pago, pedido, verificar). */
export function Cabecera() {
  const { usuario } = useSesion();
  const [enBolsa, setEnBolsa] = useState(() => leerCarrito().length);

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
        <Link className="volver-tienda" to="/" aria-label="Volver a la tienda">
          <svg className="chev" viewBox="0 0 24 24" aria-hidden="true"><path d="m15 5-7 7 7 7" /></svg>
          <span>TIENDA</span>
        </Link>
        <Link className="logo" to="/" aria-label="Origin Crow, inicio">
          <span className="ave-logo"><img src="/img/cuervo-blanco.webp" alt="" width="35" height="38" /></span>
          <span className="palabra-logo"><img src="/img/letras-nuevo.webp" alt="" width="176" height="20" /></span>
        </Link>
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

/** Mensaje de estado dentro de una página (ok, mal, aviso, info). */
export function Mensaje({ tipo = "info", titulo, children }) {
  if (!titulo && !children) return null;
  return (
    <div className={"msj-caja msj-" + tipo} role={tipo === "mal" ? "alert" : "status"}>
      {titulo && <b>{titulo}</b>}
      {children && <p>{children}</p>}
    </div>
  );
}
