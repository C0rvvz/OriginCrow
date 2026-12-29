import { createContext, useCallback, useContext, useEffect, useMemo, useState } from "react";
import apiClient from "../api/apiClient";
import { alCambiarSesion, cerrarSesionLocal, guardarSesion, leerSesion } from "../lib/sesion";

const SesionContext = createContext(null);

export function SesionProvider({ children }) {
  const [sesion, setSesion] = useState(leerSesion);

  useEffect(() => alCambiarSesion(setSesion), []);

  // Si el token guardado ya no sirve (venció o se cerró en otro lado), se descarta
  useEffect(() => {
    if (!leerSesion()) return;
    apiClient.get("/api/auth/me").catch(() => { /* el interceptor cierra la sesión si es 401 */ });
  }, []);

  const iniciar = useCallback(async (correo, password, captcha) => {
    const r = await apiClient.post("/api/auth/login", { correo: correo.trim(), password, captcha: captcha || undefined });
    return guardarSesion(r.data);
  }, []);

  /** Crea la cuenta sin abrir sesión: devuelve { correo, verificacion: "PENDIENTE" } y llega un enlace al correo. */
  const registrar = useCallback(async (datos, captcha) => {
    const r = await apiClient.post("/api/auth/register", {
      nombre: datos.nombre.trim(),
      correo: datos.correo.trim(),
      password: datos.password,
      captcha: captcha || undefined,
    });
    return r.data;
  }, []);

  const salir = useCallback(async () => {
    try { await apiClient.post("/api/auth/logout"); } catch { /* igual se cierra en el navegador */ }
    cerrarSesionLocal();
  }, []);

  const valor = useMemo(() => ({
    sesion,
    usuario: sesion?.usuario || null,
    esCliente: sesion?.usuario?.rol === "CLIENTE",
    iniciar,
    registrar,
    salir,
  }), [sesion, iniciar, registrar, salir]);

  return <SesionContext.Provider value={valor}>{children}</SesionContext.Provider>;
}

// eslint-disable-next-line react-refresh/only-export-components
export function useSesion() {
  const c = useContext(SesionContext);
  if (!c) throw new Error("useSesion debe usarse dentro de SesionProvider");
  return c;
}
