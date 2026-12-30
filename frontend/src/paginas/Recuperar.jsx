import { useState } from "react";
import { zonaSegura } from "../lib/sinCopiar";
import { Link, useSearchParams } from "react-router-dom";
import Marco, { Mensaje } from "../componentes/Marco";
import CampoClave from "../componentes/CampoClave";
import apiClient, { mensajeDeError } from "../api/apiClient";

/** Página del enlace que llega al correo: crear la contraseña nueva. */
export default function Recuperar() {
  const [params] = useSearchParams();
  const token = params.get("token") || "";
  const [d, setD] = useState({ nueva: "", repetir: "" });
  const [err, setErr] = useState({});
  const [error, setError] = useState("");
  const [listo, setListo] = useState(false);
  const [enviando, setEnviando] = useState(false);
  const cambiar = (k) => (e) => { setD((x) => ({ ...x, [k]: e.target.value })); setErr((x) => ({ ...x, [k]: undefined })); setError(""); };

  const enviar = async (e) => {
    e.preventDefault();
    const x = {};
    if (d.nueva.length < 8) x.nueva = "La contraseña debe tener al menos 8 caracteres.";
    if (d.repetir !== d.nueva) x.repetir = "Las dos contraseñas no coinciden.";
    setErr(x);
    if (Object.keys(x).length) return;
    setEnviando(true);
    try {
      await apiClient.post("/api/auth/password/reset", { token, password: d.nueva });
      setListo(true);
    } catch (er) {
      setError(mensajeDeError(er, "No pudimos cambiar la contraseña. Pide un enlace nuevo."));
    } finally {
      setEnviando(false);
    }
  };

  return (
    <Marco>
      <section className="acceso wrap" {...zonaSegura}>
        <div className="acceso-texto">
          <p className="sobre">MI CUENTA</p>
          <h1 className="titulo">Contraseña nueva</h1>
          <p className="bajada">Elige una contraseña que no uses en otras páginas. Al guardarla, se cierran las sesiones abiertas en otros dispositivos.</p>
        </div>
        {!token ? (
          <div className="tarjeta-form">
            <Mensaje tipo="aviso" titulo="Falta el enlace">Abre el enlace que te enviamos al correo, o pide uno nuevo.</Mensaje>
            <Link className="btn negro ancho" to="/cuenta?modo=recuperar">PEDIR UN ENLACE NUEVO</Link>
          </div>
        ) : listo ? (
          <div className="tarjeta-form">
            <Mensaje tipo="ok" titulo="Listo">Ya puedes entrar con tu contraseña nueva.</Mensaje>
            <Link className="btn negro ancho" to="/cuenta">INICIAR SESIÓN</Link>
          </div>
        ) : (
          <form className="tarjeta-form" onSubmit={enviar} noValidate>
            <h2>Crea tu contraseña</h2>
            <CampoClave id="nueva" etiqueta="Contraseña nueva" valor={d.nueva} alCambiar={cambiar("nueva")} autoComplete="new-password" error={err.nueva} ayuda="Mínimo 8 caracteres." />
            <CampoClave id="repetir" etiqueta="Repite la contraseña" valor={d.repetir} alCambiar={cambiar("repetir")} autoComplete="new-password" error={err.repetir} />
            {error && <Mensaje tipo="mal">{error} <Link to="/cuenta?modo=recuperar">Pedir otro enlace</Link></Mensaje>}
            <button className="btn negro ancho" disabled={enviando} aria-busy={enviando}>{enviando ? "UN MOMENTO…" : "GUARDAR CONTRASEÑA"}</button>
          </form>
        )}
      </section>
    </Marco>
  );
}
