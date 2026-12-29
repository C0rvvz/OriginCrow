import { useCallback, useEffect } from "react";
import { Outlet } from "react-router-dom";
import cssTienda from "../tienda/tienda.css?inline";
import cssPaginas from "../estilos/paginas.css?inline";
import { useEstilos } from "../lib/estilos";
import { iniciarCargaImagenes } from "../lib/cargaImagenes";
import Accesibilidad from "./Accesibilidad";
import CierreInactividad from "./CierreInactividad";
import { useSesion } from "../contexto/SesionContext";

/** Envuelve las páginas de la tienda: les pone sus estilos y el bloque gris de las fotos que cargan. */
export default function AreaTienda() {
  useEstilos("css-tienda", cssTienda);
  useEstilos("css-paginas", cssPaginas);
  useEffect(() => iniciarCargaImagenes(document.body), []);
  const { usuario, salir } = useSesion();
  const cerrarPorInactividad = useCallback(async () => {
    await salir();
    window.dispatchEvent(new CustomEvent("oc-aviso", { detail: { titulo: "Sesión cerrada", texto: "Cerramos tu sesión por 15 minutos sin uso. Tu bolsa sigue guardada." } }));
  }, [salir]);
  return (
    <>
      <Outlet />
      <Accesibilidad />
      {usuario && <CierreInactividad minutos={15} alCerrar={cerrarPorInactividad} clave="oc-actividad-tienda" />}
    </>
  );
}
