/**
 * Mientras una foto de la tienda carga se ve un bloque gris con brillo (no el texto alternativo
 * ni el ícono de imagen rota). Si falla, la foto rota se cambia de inmediato por un bloque
 * transparente (el brillo sigue debajo) y se reintenta tres veces; si sigue fallando queda un
 * bloque gris quieto, y se vuelve a intentar cuando regresa la conexión o vuelves a la pestaña.
 * Si la foto tiene vista previa (lib/previas.json, la genera scripts/generar-previas.py), mientras
 * carga se ve primero esa versión diminuta y borrosa y encima aparece la foto completa: carga por partes.
 * Funciona también con las fotos que el motor de la tienda pinta con innerHTML.
 */
const ESPERAS = [700, 2000, 6000];
const PROPIO = /([?&])r=\d+$/;
// imagen vacía para tapar el ícono de foto rota mientras se reintenta
const VACIA = "data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7";
// bloque gris final si la foto no llega
const GRIS = "data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='4' height='5'%3E%3Crect width='4' height='5' fill='%23e6e4e0'/%3E%3C/svg%3E";

const sinReintento = (src) => src.replace(PROPIO, "");
const conReintento = (src, n) => {
  const base = sinReintento(src);
  return `${base}${base.includes("?") ? "&" : "?"}r=${n}`;
};
// las ilustraciones transparentes (cuervos y logos) no llevan bloque gris: detrás de un dibujo se ve como una caja
const DIBUJO = /\/img\/(cuervo|marca)\//;
const ignorar = (src) => !src || src.startsWith("data:") || src.startsWith("blob:") || DIBUJO.test(src);
const fallidas = new Set();

// ---- vistas previas diminutas: se piden una sola vez, en un archivo aparte que el navegador guarda ----
let previas = null, pidiendo = null;
function cargarPrevias() {
  if (!pidiendo) {
    pidiendo = import("./previas.json")
      .then((m) => { previas = m.default || {}; document.querySelectorAll("img.img-cargando, img.img-fallo").forEach(ponerPrevia); })
      .catch(() => { previas = {}; });
  }
  return pidiendo;
}
function clave(src) {
  try {
    const u = new URL(src, window.location.href);
    return u.origin === window.location.origin ? decodeURIComponent(u.pathname) : null;
  } catch { return null; }
}
function ponerPrevia(img) {
  if (!previas || img._ocPrevia) return;
  const k = clave(sinReintento(img._ocOrigen || img.getAttribute("src") || ""));
  const dato = k && previas[k];
  if (!dato) return;
  const cs = getComputedStyle(img);
  Object.assign(img.style, {
    backgroundImage: `url("${dato}")`,
    backgroundSize: cs.objectFit === "contain" || cs.objectFit === "scale-down" ? "contain" : cs.objectFit === "fill" ? "100% 100%" : "cover",
    backgroundPosition: cs.objectPosition,
    backgroundRepeat: "no-repeat",
  });
  img.classList.add("img-previa");
  img._ocPrevia = true;
  // si ya falló del todo, se deja la previa borrosa en vez del bloque gris
  if (img.classList.contains("img-fallo") && (img.getAttribute("src") || "") === GRIS) poner(img, VACIA);
}
function quitarPrevia(img) {
  if (!img._ocPrevia) return;
  img._ocPrevia = false;
  Object.assign(img.style, { backgroundImage: "", backgroundSize: "", backgroundPosition: "", backgroundRepeat: "" });
  img.classList.remove("img-previa");
}

/** Cambia la foto sin que el vigilante lo tome como una foto nueva. */
function poner(img, src) {
  img._ocPropio = true;
  img.src = src;
}

function alCargar(e) {
  const img = e.currentTarget;
  if ((img.getAttribute("src") || "").startsWith("data:") && img._ocOrigen) return; // es el relleno, no la foto
  img.classList.remove("img-cargando", "img-fallo");
  fallidas.delete(img);
  img._ocOrigen = null;
  // con vista previa la foto nítida aparece encima de la borrosa; sin ella, se desvanece desde el gris
  if (img._ocPrevia) quitarPrevia(img);
  else if (img._ocEspero) img.classList.add("img-lista");
}

function alFallar(e) {
  const img = e.currentTarget;
  const src = img.getAttribute("src") || "";
  if (ignorar(src)) return;
  const origen = img._ocOrigen || sinReintento(src);
  img._ocOrigen = origen;
  const n = img._ocIntentos || 0;
  if (n < ESPERAS.length) {
    img._ocIntentos = n + 1;
    img.classList.add("img-cargando");
    ponerPrevia(img);
    poner(img, VACIA);
    setTimeout(() => {
      if (img.isConnected && img._ocOrigen === origen) poner(img, conReintento(origen, n + 1));
    }, ESPERAS[n]);
  } else {
    img.classList.remove("img-cargando");
    img.classList.add("img-fallo");
    ponerPrevia(img);
    poner(img, img._ocPrevia ? VACIA : GRIS);
    fallidas.add(img);
  }
}

/** Cuando vuelve la conexión o la pestaña, se intenta otra vez con las fotos que no llegaron. */
function reintentarFallidas() {
  fallidas.forEach((img) => {
    if (!img.isConnected || !img._ocOrigen) { fallidas.delete(img); return; }
    fallidas.delete(img);
    img._ocIntentos = ESPERAS.length - 1; // un intento más; si falla, vuelve al gris
    img.classList.remove("img-fallo");
    img.classList.add("img-cargando");
    poner(img, conReintento(img._ocOrigen, 9));
  });
}

/** Revisa una foto: la primera vez le pone los avisos de carga; cada vez mira en qué estado está. */
function vigilar(img, srcNuevo = false) {
  if (!img._ocVigilada) {
    img._ocVigilada = true;
    img.addEventListener("load", alCargar);
    img.addEventListener("error", alFallar);
  }
  if (srcNuevo) {
    if (img._ocPropio) { img._ocPropio = false; return; } // el cambio lo hicimos nosotros
    img._ocIntentos = 0;
    img._ocOrigen = null;
    fallidas.delete(img);
    quitarPrevia(img);
    img.classList.remove("img-fallo", "img-lista");
  }
  const src = img.getAttribute("src") || "";
  if (ignorar(src)) return;
  if (!img.complete) {
    img._ocEspero = true;
    img.classList.add("img-cargando");
    ponerPrevia(img);
  } else if (img.naturalWidth === 0) {
    alFallar({ currentTarget: img });
  }
}

function revisar(nodo) {
  if (nodo.nodeType !== 1) return;
  if (nodo.tagName === "IMG") vigilar(nodo);
  else nodo.querySelectorAll?.("img").forEach((img) => vigilar(img));
}

/** Empieza a vigilar las fotos dentro de `raiz`. Devuelve la función para dejar de hacerlo. */
export function iniciarCargaImagenes(raiz = document.body) {
  cargarPrevias();
  revisar(raiz);
  const obs = new MutationObserver((cambios) => {
    for (const c of cambios) {
      if (c.type === "attributes") vigilar(c.target, true);
      else c.addedNodes.forEach(revisar);
    }
  });
  obs.observe(raiz, { childList: true, subtree: true, attributes: true, attributeFilter: ["src"] });
  const alVolver = () => { if (document.visibilityState === "visible") reintentarFallidas(); };
  window.addEventListener("online", reintentarFallidas);
  document.addEventListener("visibilitychange", alVolver);
  return () => {
    obs.disconnect();
    window.removeEventListener("online", reintentarFallidas);
    document.removeEventListener("visibilitychange", alVolver);
    fallidas.clear();
  };
}
