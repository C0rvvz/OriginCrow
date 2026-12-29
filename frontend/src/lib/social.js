/* Entrar con Google o Facebook.
 * El navegador pide el token al proveedor y el backend lo verifica con Google/Facebook antes
 * de abrir la sesión (POST /api/auth/social/google|facebook). Los ids públicos vienen de
 * GET /api/auth/social/config; si no están configurados en el .env, los botones avisan "muy pronto". */
import apiClient from "../api/apiClient";
import { guardarSesion } from "./sesion";

let config = null;
const scripts = {};

export function configSocial() {
  if (!config) {
    config = apiClient.get("/api/auth/social/config")
      .then((r) => r.data || {})
      .catch(() => ({}));
  }
  return config;
}

function cargarScript(src) {
  if (!scripts[src]) {
    scripts[src] = new Promise((ok, mal) => {
      const s = document.createElement("script");
      s.src = src; s.async = true; s.defer = true;
      s.onload = ok; s.onerror = () => { delete scripts[src]; mal(new Error("No cargó " + src)); };
      document.head.appendChild(s);
    });
  }
  return scripts[src];
}

async function entrar(proveedor, token) {
  const r = await apiClient.post(`/api/auth/social/${proveedor}`, { token });
  return guardarSesion(r.data);
}

/** Mensaje entendible para quien compra. */
export function errorSocial(error, proveedor) {
  const m = error?.response?.data?.mensaje || error?.response?.data?.message;
  if (m) return m;
  return `No pudimos entrar con ${proveedor}. Inténtalo de nuevo o usa tu correo.`;
}

/**
 * Pinta el botón oficial de Google (redondo) dentro de `caja`.
 * Devuelve false si Google no está configurado, para que quien llama muestre su propio botón.
 */
export async function pintarGoogle(caja, { alEntrar, alFallar }) {
  const { google: clientId } = await configSocial();
  if (!clientId || !caja) return false;
  await cargarScript("https://accounts.google.com/gsi/client");
  const g = window.google?.accounts?.id;
  if (!g) return false;
  g.initialize({
    client_id: clientId,
    ux_mode: "popup",
    callback: (resp) => entrar("google", resp.credential).then(alEntrar).catch((e) => alFallar?.(errorSocial(e, "Google"))),
  });
  caja.innerHTML = "";
  g.renderButton(caja, { type: "icon", shape: "circle", theme: "outline", size: "large", locale: "es" });
  return true;
}

/** Abre la ventana de Facebook. Lanza un Error con mensaje si no se pudo. */
export async function entrarConFacebook() {
  const { facebook: appId } = await configSocial();
  if (!appId) { const e = new Error("pronto"); e.pronto = true; throw e; }
  if (!window.FB) {
    await cargarScript("https://connect.facebook.net/es_LA/sdk.js");
    window.FB.init({ appId, cookie: false, xfbml: false, version: "v21.0" });
  }
  const token = await new Promise((ok, mal) => {
    window.FB.login((r) => (r.authResponse?.accessToken ? ok(r.authResponse.accessToken) : mal(new Error("Cancelaste el inicio con Facebook."))), { scope: "email,public_profile" });
  });
  try {
    return await entrar("facebook", token);
  } catch (e) {
    throw new Error(errorSocial(e, "Facebook"));
  }
}
