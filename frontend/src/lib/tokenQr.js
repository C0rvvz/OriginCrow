/** Saca el código de la prenda (OC-2026-0007-B04D) de lo que trae un QR: el código solo o la URL de verificación. */
export function tokenDesdeQr(texto) {
  const t = (texto || "").trim();
  const directo = t.match(/OC-\d{4}-\d{4}-[0-9A-Z]{4}/i);
  if (directo) return directo[0].toUpperCase();
  try {
    const u = new URL(t);
    const partes = u.pathname.split("/").filter(Boolean);
    const i = partes.findIndex((p) => p === "verificar" || p === "qr");
    const tok = i >= 0 ? partes[i + 1] : partes[partes.length - 1];
    if (tok && /^[A-Za-z0-9-]{4,60}$/.test(tok)) return decodeURIComponent(tok).toUpperCase();
  } catch { /* no es una URL */ }
  return /^[A-Za-z0-9-]{4,60}$/.test(t) ? t.toUpperCase() : null;
}
