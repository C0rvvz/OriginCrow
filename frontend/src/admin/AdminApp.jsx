import { PasoRobot, useCaptchaActivo } from "../componentes/Captcha";
import { useCallback, useEffect, useState } from "react";
import { Link, NavLink, Navigate, Outlet, Route, Routes, useLocation, useNavigate } from "react-router-dom";
import cssAdmin from "./admin.css?inline";
import { useEstilos } from "../lib/estilos";
import { iniciarCargaImagenes } from "../lib/cargaImagenes";
import { useSesion } from "../contexto/SesionContext";
import { AvisosProvider, Msj } from "./ui/ui";
import { mensajeDeError, nombreRol, puede } from "./api";
import Inicio from "./paginas/Inicio";
import Estudio from "./paginas/Estudio";
import Disenos from "./paginas/Disenos";
import Productos from "./paginas/Productos";
import Produccion from "./paginas/Produccion";
import Etiquetas from "./paginas/Etiquetas";
import Pedidos from "./paginas/Pedidos";
import Inventario from "./paginas/Inventario";
import Usuarios from "./paginas/Usuarios";
import Reportes from "./paginas/Reportes";
import Seguridad from "./paginas/Seguridad";
import CierreInactividad from "../componentes/CierreInactividad";
import { sinCopiar, zonaSegura, sinAutocorregir } from "../lib/sinCopiar";

const I = {
  inicio: "M4 11 12 4l8 7v9h-5v-6H9v6H4z",
  estudio: "M8 3l-5 3 2 4 2-1v12h10V9l2 1 2-4-5-3c-.5 1.7-2 3-4 3S8.5 4.7 8 3z",
  disenos: "M12 3l9 5-9 5-9-5zM3 13l9 5 9-5",
  productos: "M5 8h14l-1 13H6zM9 8V6a3 3 0 0 1 6 0v2",
  produccion: "M3 21V9l6 4V9l6 4V5l6 4v12z",
  pedidos: "M3 8l9-5 9 5v8l-9 5-9-5zM3 8l9 5 9-5M12 13v8",
  inventario: "M4 4h6v6H4zM14 4h6v6h-6zM4 14h6v6H4zM14 14h6v6h-6z",
  usuarios: "M9 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8zM2 21c1-4 4-6 7-6s6 2 7 6M17 11a3 3 0 1 0 0-6M18 15c2 .6 3.5 2.6 4 6",
  reportes: "M4 20V10M10 20V4M16 20v-7M22 20H2",
  seguridad: "M12 3 4 6v6c0 5 3.5 8 8 9 4.5-1 8-4 8-9V6zM9 12l2 2 4-4",
};
const Ico = ({ d }) => <svg viewBox="0 0 24 24" aria-hidden="true"><path d={d} /></svg>;

const MENU = [
  ["/admin", "Inicio", "inicio", null],
  ["/admin/estudio", "Estudio de diseño", "estudio", "disenar"],
  ["/admin/disenos", "Diseños", "disenos", "disenar"],
  ["/admin/productos", "Productos", "productos", null],
  ["/admin/produccion", "Producción y calidad", "produccion", "verProduccion"],
  ["/admin/pedidos", "Pedidos", "pedidos", "pedidos"],
  ["/admin/inventario", "Inventario", "inventario", null],
  ["sep"],
  ["/admin/usuarios", "Usuarios", "usuarios", "usuarios"],
  ["/admin/reportes", "Reportes", "reportes", "reportes"],
  ["/admin/seguridad", "Seguridad", "seguridad", "usuarios"],
];

function Entrar() {
  useEstilos("css-admin", cssAdmin);
  const { iniciar, salir } = useSesion();
  const navegar = useNavigate();
  const ubicacion = useLocation();
  const [datos, setDatos] = useState({ correo: "", password: "" });
  const [error, setError] = useState("");
  const [enviando, setEnviando] = useState(false);
  const captchaActivo = useCaptchaActivo();
  const [paso, setPaso] = useState("form");
  const [intento, setIntento] = useState(0);
  const [errCaptcha, setErrCaptcha] = useState("");
  const [motivo] = useState(() => {
    const q = new URLSearchParams(ubicacion.search).get("motivo");
    let guardado = null;
    try { guardado = sessionStorage.getItem("oc-motivo-salida"); sessionStorage.removeItem("oc-motivo-salida"); } catch { /* nada */ }
    return q || guardado;
  });

  const enviar = async (e, tokenRobot) => {
    if (e) e.preventDefault();
    setError("");
    if (!datos.correo.trim() || !datos.password) { setError("Escribe tu correo y tu contraseña."); return; }
    if (captchaActivo && !tokenRobot) { setErrCaptcha(""); setIntento((n) => n + 1); setPaso("robot"); return; }
    setEnviando(true);
    try {
      const s = await iniciar(datos.correo, datos.password, tokenRobot);
      if (s.usuario.rol === "CLIENTE") {
        await salir();
        setError("Esta es una cuenta de cliente. El panel es solo para el equipo de Origin Crow.");
      } else {
        navegar(ubicacion.state?.desde || "/admin", { replace: true });
      }
    } catch (err) {
      const s = err.response?.status;
      if (err.response?.data?.codigo === "CAPTCHA") { setErrCaptcha(mensajeDeError(err)); setIntento((n) => n + 1); setPaso("robot"); return; }
      setError(s === 400 || s === 401 ? "El correo o la contraseña no coinciden." : mensajeDeError(err));
    } finally {
      setEnviando(false);
    }
    setPaso("form");
  };

  return (
    <div className="entrar" {...zonaSegura}>
      {paso === "robot" ? (
        <div className="entrar-robot">
          <div className="marca">
            <img src="/img/cuervo-blanco.webp" alt="" />
            <b>ORIGIN CROW</b>
            <small>PANEL DEL EQUIPO</small>
          </div>
          {enviando ? <p className="nota" style={{ textAlign: "center" }}>Entrando…</p> : (
            <PasoRobot key={intento} oscuro error={errCaptcha} alToken={(t) => enviar(null, t)} alVolver={() => { setPaso("form"); setErrCaptcha(""); }} />
          )}
        </div>
      ) : (
      <form onSubmit={enviar} noValidate>
        <div className="marca">
          <img src="/img/cuervo-blanco.webp" alt="" />
          <b>ORIGIN CROW</b>
          <small>PANEL DEL EQUIPO</small>
        </div>
        <label className="campo"><span>Correo</span><input {...sinAutocorregir} id="correo" type="email" autoComplete="username" value={datos.correo} onChange={(e) => setDatos({ ...datos, correo: e.target.value })} /></label>
        <label className="campo"><span>Contraseña</span><input {...sinCopiar} id="password" type="password" autoComplete="current-password" value={datos.password} onChange={(e) => setDatos({ ...datos, password: e.target.value })} /></label>
        {!error && motivo === "inactividad" && <Msj tipo="aviso">Cerramos tu sesión por 2 minutos sin uso. Vuelve a entrar.</Msj>}
        {!error && motivo === "sesion" && <Msj tipo="aviso">Tu sesión se cerró porque se inició en otro dispositivo o la cerró un administrador.</Msj>}
        {error && <Msj tipo="mal">{error}</Msj>}
        <button className="b azul" style={{ width: "100%", minHeight: 40 }} disabled={enviando} aria-busy={enviando}>{enviando ? "Entrando…" : "Entrar"}</button>
        <p className="nota" style={{ textAlign: "center", marginTop: 14 }}><Link to="/">Ir a la tienda</Link></p>
      </form>
      )}
    </div>
  );
}

function Marco() {
  // los estilos del panel no se cargan en el estudio, que trae los suyos (sus clases se llaman igual)
  useEstilos("css-admin", cssAdmin);
  // fotos del panel: bloque gris con destello mientras cargan (igual que en la tienda)
  useEffect(() => iniciarCargaImagenes(document.body), []);
  const { usuario, salir } = useSesion();
  const ubicacion = useLocation();
  const [abierto, setAbierto] = useState(false);
  useEffect(() => { setAbierto(false); }, [ubicacion.pathname]);

  const visibles = MENU.filter(([, , , accion]) => !accion || puede(usuario, accion));
  return (
    <div className={"adm" + (abierto ? " menu-abierto" : "")}>
      <div className="adm-velo" onClick={() => setAbierto(false)} />
      <aside className="adm-lado" aria-label="Menú del panel">
        <Link className="adm-marca" to="/admin"><img src="/img/cuervo-blanco.webp" alt="" /><span><b>ORIGIN CROW</b><small>PANEL</small></span></Link>
        <nav className="adm-nav">
          {visibles.map(([ruta, texto, ico], i) => ruta === "sep"
            ? (i < visibles.length - 1 ? <div className="sep" key={i} /> : null)
            : <NavLink key={ruta} to={ruta} end={ruta === "/admin"} className={({ isActive }) => (isActive ? "activo" : "")}><Ico d={I[ico]} />{texto}</NavLink>)}
        </nav>
        <div className="adm-yo">
          <div><b>{usuario.nombre}</b><small>{nombreRol(usuario.rol).toUpperCase()}</small></div>
          <div className="fila"><Link className="b chico" to="/">Ver tienda</Link><button className="b chico" onClick={salir}>Salir</button></div>
        </div>
      </aside>
      <div className="adm-cuerpo">
        <header className="adm-sup">
          <button className="x" onClick={() => setAbierto(true)} aria-label="Abrir menú"><svg viewBox="0 0 24 24"><path d="M4 6h16M4 12h16M4 18h16" /></svg></button>
          <img src="/img/cuervo-blanco.webp" alt="" /><b>Panel</b>
        </header>
        <main className="adm-main"><Outlet /></main>
      </div>
    </div>
  );
}

/** Solo deja pasar al personal con el permiso de esa página. */
function Protegida({ accion, children }) {
  const { usuario } = useSesion();
  const ubicacion = useLocation();
  if (!usuario) return <Navigate to="/admin/entrar" replace state={{ desde: ubicacion.pathname + ubicacion.search }} />;
  if (usuario.rol === "CLIENTE") return <Navigate to="/admin/entrar" replace />;
  if (accion && !puede(usuario, accion)) {
    return <Msj tipo="aviso" titulo="Sin permiso">Tu rol ({nombreRol(usuario.rol)}) no tiene acceso a esta sección.</Msj>;
  }
  return children;
}

/** El panel se cierra solo tras 2 minutos sin uso (avisa 30 s antes). */
function SesionEquipo() {
  const { usuario, salir } = useSesion();
  const navegar = useNavigate();
  const cerrar = useCallback(async () => { await salir(); navegar("/admin/entrar?motivo=inactividad", { replace: true }); }, [salir, navegar]);
  if (!usuario || usuario.rol === "CLIENTE") return null;
  return <CierreInactividad minutos={2} alCerrar={cerrar} clave="oc-actividad-admin" />;
}

export default function AdminApp() {
  return (
    <AvisosProvider>
      <SesionEquipo />
      <Routes>
        <Route path="entrar" element={<Entrar />} />
        <Route path="estudio" element={<Protegida accion="disenar"><Estudio /></Protegida>} />
        <Route element={<Protegida><Marco /></Protegida>}>
          <Route index element={<Inicio />} />
          <Route path="disenos" element={<Protegida accion="disenar"><Disenos /></Protegida>} />
          <Route path="productos" element={<Productos />} />
          <Route path="produccion" element={<Protegida accion="verProduccion"><Produccion /></Protegida>} />
          <Route path="produccion/:id/etiquetas" element={<Protegida accion="verProduccion"><Etiquetas /></Protegida>} />
          <Route path="pedidos" element={<Protegida accion="pedidos"><Pedidos /></Protegida>} />
          <Route path="inventario" element={<Inventario />} />
          <Route path="usuarios" element={<Protegida accion="usuarios"><Usuarios /></Protegida>} />
          <Route path="reportes" element={<Protegida accion="reportes"><Reportes /></Protegida>} />
          <Route path="seguridad" element={<Protegida accion="usuarios"><Seguridad /></Protegida>} />
          <Route path="*" element={<Msj tipo="aviso" titulo="Esta sección no existe"><Link to="/admin">Volver al inicio del panel</Link></Msj>} />
        </Route>
      </Routes>
    </AvisosProvider>
  );
}
