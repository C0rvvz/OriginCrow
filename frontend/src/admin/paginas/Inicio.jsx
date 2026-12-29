import { Link } from "react-router-dom";
import { useSesion } from "../../contexto/SesionContext";
import { leer, nombreRol, puede } from "../api";
import { Cargando, Msj, useDatos } from "../ui/ui";

/** Inicio del panel: lo pendiente según el rol. Las cifras de ventas viven en Reportes. */
export default function Inicio() {
  const { usuario } = useSesion();
  const { datos, cargando, error } = useDatos(async () => {
    const tareas = {
      pagados: puede(usuario, "pedidos") ? leer("/api/orders?estado=PAGADO").catch(() => []) : [],
      pendientesPago: puede(usuario, "pedidos") ? leer("/api/orders?estado=PENDIENTE_PAGO").catch(() => []) : [],
      revision: puede(usuario, "disenar") ? leer("/api/designs").then((ds) => ds.filter((d) => d.estado === "EN_REVISION")).catch(() => []) : [],
      enCalidad: puede(usuario, "verProduccion") ? leer("/api/garment-units/estado-produccion/EN_CALIDAD").catch(() => []) : [],
      creadas: puede(usuario, "verProduccion") ? leer("/api/garment-units/estado-produccion/CREADA").catch(() => []) : [],
    };
    const claves = Object.keys(tareas);
    const valores = await Promise.all(Object.values(tareas));
    return Object.fromEntries(claves.map((k, i) => [k, valores[i]]));
  }, [usuario?.rol]);

  const pendientes = datos ? [
    puede(usuario, "pedidos") && [datos.pagados.length, "pedidos pagados por enviar", "/admin/pedidos?estado=PAGADO"],
    puede(usuario, "pedidos") && [datos.pendientesPago.length, "pedidos esperando pago", "/admin/pedidos?estado=PENDIENTE_PAGO"],
    puede(usuario, "aprobarDiseno") && [datos.revision.length, "diseños esperando aprobación", "/admin/disenos?estado=EN_REVISION"],
    puede(usuario, "disenar") && !puede(usuario, "aprobarDiseno") && [datos.revision.length, "diseños en revisión", "/admin/disenos?estado=EN_REVISION"],
    puede(usuario, "calidad") && [datos.enCalidad.length, "prendas esperando control de calidad", "/admin/produccion"],
    puede(usuario, "producir") && [datos.creadas.length, "prendas por producir", "/admin/produccion"],
  ].filter(Boolean) : [];

  return (
    <>
      <div className="pag-cab">
        <div>
          <h1>Hola, {usuario.nombre.split(" ")[0]}</h1>
          <p>{nombreRol(usuario.rol)} · esto es lo que necesita tu atención hoy.</p>
        </div>
      </div>
      {error && <Msj tipo="mal">{error}</Msj>}
      {cargando && !datos && <Cargando filas={2} />}
      {datos && (
        <div className="caja">
          <h2>Pendientes</h2>
          {pendientes.every(([n]) => !n) && <p className="nota" style={{ margin: 0 }}>Nada pendiente por ahora.</p>}
          <div className="barras">
            {pendientes.filter(([n]) => n).map(([n, texto, ruta]) => (
              <Link key={texto} to={ruta} className="barra-fila oro" style={{ textDecoration: "none" }}>
                <b style={{ fontSize: 22 }}>{n}</b><span>{texto}</span><span className="b chico">Ver</span>
              </Link>
            ))}
          </div>
        </div>
      )}
    </>
  );
}
