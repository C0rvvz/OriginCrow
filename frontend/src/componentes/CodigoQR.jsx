import qrcode from "qrcode-generator";
import { useMemo } from "react";

/**
 * QR de una prenda dibujado en el navegador (SVG nítido a cualquier tamaño), con el cuervo en el centro.
 * Usa corrección de errores alta (H) para que el cuervo encima no impida leerlo.
 */
export default function CodigoQR({ texto, etiqueta = "Código QR de la prenda" }) {
  const { tam, trazo } = useMemo(() => {
    const qr = qrcode(0, "H");
    qr.addData(texto);
    qr.make();
    const n = qr.getModuleCount();
    let d = "";
    for (let y = 0; y < n; y++) for (let x = 0; x < n; x++) if (qr.isDark(y, x)) d += `M${x} ${y}h1v1h-1z`;
    return { tam: n, trazo: d };
  }, [texto]);
  return (
    <span className="codigo-qr">
      <svg viewBox={`-2 -2 ${tam + 4} ${tam + 4}`} shape-rendering="crispEdges" role="img" aria-label={etiqueta}>
        <rect x="-2" y="-2" width={tam + 4} height={tam + 4} fill="#fff" />
        <path d={trazo} fill="#0b0a0c" />
      </svg>
      <span className="codigo-qr-ave" aria-hidden="true"><img src="/img/cuervo-negro.webp" alt="" /></span>
    </span>
  );
}
