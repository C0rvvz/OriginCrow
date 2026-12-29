import { useEffect, useRef, useState } from "react";
import { zonaSegura } from "../lib/sinCopiar";
import { Link, useNavigate, useSearchParams } from "react-router-dom";
import Marco, { Mensaje } from "../componentes/Marco";
import SobreCorreo from "../componentes/SobreCorreo";
import apiClient, { mensajeDeError } from "../api/apiClient";
import { guardarSesion } from "../lib/sesion";
import { borrarPendiente, leerPendiente } from "../lib/verificacion";

/** Página del enlace que llega al correo: confirma la cuenta y abre la sesión. */
export default function ConfirmarCorreo() {
  const [params] = useSearchParams();
  const token = params.get("token") || "";
  const navegar = useNavigate();
  const [r, setR] = useState({ estado: token ? "cargando" : "sin-token" });
  const pedido = useRef(false);

  useEffect(() => {
    // el enlace sirve una sola vez: no repetir la petición (StrictMode monta dos veces)
    if (!token || pedido.current) return;
    pedido.current = true;
    // quita el token de la barra de direcciones y del historial
    window.history.replaceState(null, "", "/verificar-correo");
    apiClient.post("/api/auth/email/verify", { token })
      .then((x) => {
        guardarSesion(x.data);
        borrarPendiente();
        setR({ estado: "ok", nombre: (x.data.nombre || "").split(" ")[0] });
        setTimeout(() => navegar("/cuenta", { replace: true }), 2200);
      })
      .catch((e) => setR({ estado: "mal", texto: mensajeDeError(e, "El enlace no es válido. Pide uno nuevo.") }));
  }, [token, navegar]);

  const yaConfirmada = r.estado === "mal" && /ya está confirmado/i.test(r.texto);

  return (
    <Marco>
      <section className="verifica wrap" {...zonaSegura}>
        <div className="verifica-tarjeta" aria-live="polite">
          <SobreCorreo />
          {r.estado === "cargando" && (<><h1>Confirmando tu correo…</h1><div className="cargando-lista" aria-busy="true"><i /><i /><i /></div></>)}
          {r.estado === "ok" && (
            <>
              <h1>{r.nombre ? `¡Listo, ${r.nombre}!` : "¡Listo!"}</h1>
              <p className="verifica-texto">Tu correo quedó confirmado y ya iniciaste sesión. Te llevamos a tu cuenta.</p>
              <Link className="btn negro" to="/cuenta" replace>IR A MI CUENTA</Link>
            </>
          )}
          {r.estado === "mal" && (
            <>
              <h1>{yaConfirmada ? "Tu correo ya está confirmado" : "No pudimos confirmar tu correo"}</h1>
              {!yaConfirmada && <Mensaje tipo="mal">{r.texto}</Mensaje>}
              <div className="verifica-acciones">
                <Link className="btn negro" to="/cuenta">INICIAR SESIÓN</Link>
                {!yaConfirmada && leerPendiente() && <Link className="btn linea" to="/verifica-tu-correo">PEDIR OTRO ENLACE</Link>}
              </div>
              {!yaConfirmada && !leerPendiente() && <p className="verifica-pie">Inicia sesión con tu correo y contraseña: si la cuenta sigue pendiente, te mostramos cómo pedir otro enlace.</p>}
            </>
          )}
          {r.estado === "sin-token" && (
            <>
              <h1>Falta el enlace</h1>
              <p className="verifica-texto">Abre el enlace del correo que te enviamos al crear tu cuenta.</p>
              <Link className="btn negro" to="/cuenta">INICIAR SESIÓN</Link>
            </>
          )}
        </div>
      </section>
    </Marco>
  );
}
