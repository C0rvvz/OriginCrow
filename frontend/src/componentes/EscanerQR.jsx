import { useEffect, useRef, useState } from "react";
import { tokenDesdeQr } from "../lib/tokenQr";

/**
 * Escáner de QR con la cámara, dentro de la página (no abre otra app). Usa el lector del navegador si lo
 * tiene (Chrome, Android) y si no, jsQR (por ejemplo Safari en iPhone), que se carga solo al abrir el escáner.
 * Al leer un QR de Origin Crow llama a alLeer(codigo). La cámara se apaga al cerrar.
 */
export default function EscanerQR({ alLeer, alCerrar, titulo = "Escanea el QR de la etiqueta" }) {
  const video = useRef(null);
  const [estado, setEstado] = useState("abriendo"); // abriendo | leyendo | error | otro
  const [error, setError] = useState("");
  // las funciones de la página pueden cambiar en cada render; la cámara no se reinicia por eso
  const leerRef = useRef(alLeer), cerrarRef = useRef(alCerrar);
  useEffect(() => { leerRef.current = alLeer; cerrarRef.current = alCerrar; });

  useEffect(() => {
    let flujo = null, vivo = true, temporizador = 0, detector = null, jsQR = null;
    const lienzo = document.createElement("canvas");
    const ctx = lienzo.getContext("2d", { willReadFrequently: true });

    const leer = async () => {
      if (!vivo) return;
      const v = video.current;
      if (v && v.readyState >= 2 && v.videoWidth) {
        let texto = null;
        try {
          if (detector) {
            const r = await detector.detect(v);
            texto = r[0]?.rawValue || null;
          } else if (jsQR) {
            const escala = Math.min(1, 640 / v.videoWidth);
            lienzo.width = Math.round(v.videoWidth * escala); lienzo.height = Math.round(v.videoHeight * escala);
            ctx.drawImage(v, 0, 0, lienzo.width, lienzo.height);
            const img = ctx.getImageData(0, 0, lienzo.width, lienzo.height);
            texto = jsQR(img.data, img.width, img.height, { inversionAttempts: "dontInvert" })?.data || null;
          }
        } catch { /* un cuadro que no se pudo leer: se intenta con el siguiente */ }
        if (texto) {
          const codigo = tokenDesdeQr(texto);
          if (codigo) { if (navigator.vibrate) navigator.vibrate(60); leerRef.current(codigo); return; }
          setEstado("otro");
        }
      }
      temporizador = window.setTimeout(leer, 180);
    };

    (async () => {
      if (!navigator.mediaDevices?.getUserMedia) {
        setEstado("error"); setError("Este navegador no deja usar la cámara aquí. Escribe el código que está debajo del QR.");
        return;
      }
      try {
        flujo = await navigator.mediaDevices.getUserMedia({ video: { facingMode: { ideal: "environment" } }, audio: false });
        if (!vivo) { flujo.getTracks().forEach((t) => t.stop()); return; }
        video.current.srcObject = flujo;
        await video.current.play().catch(() => {});
        if ("BarcodeDetector" in window) {
          try { detector = new window.BarcodeDetector({ formats: ["qr_code"] }); } catch { detector = null; }
        }
        if (!detector) jsQR = (await import("jsqr")).default;
        setEstado("leyendo");
        leer();
      } catch (e) {
        setEstado("error");
        setError(e?.name === "NotAllowedError"
          ? "No diste permiso para usar la cámara. Puedes activarlo en los ajustes del navegador o escribir el código."
          : "No encontramos una cámara disponible. Escribe el código que está debajo del QR.");
      }
    })();

    const tecla = (e) => { if (e.key === "Escape") cerrarRef.current(); };
    window.addEventListener("keydown", tecla);
    return () => {
      vivo = false;
      window.clearTimeout(temporizador);
      window.removeEventListener("keydown", tecla);
      if (flujo) flujo.getTracks().forEach((t) => t.stop());
    };
  }, []);

  return (
    <div className="escaner-capa" role="dialog" aria-modal="true" aria-label={titulo} onClick={(e) => e.target === e.currentTarget && alCerrar()}>
      <div className="escaner">
        <div className="escaner-cab">
          <b>{titulo}</b>
          <button type="button" className="escaner-x" onClick={alCerrar} aria-label="Cerrar el escáner">
            <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M6 6l12 12M18 6 6 18" /></svg>
          </button>
        </div>
        <div className={"escaner-visor" + (estado === "leyendo" || estado === "otro" ? " activo" : "") + (estado === "abriendo" ? " esperando" : "")}>
          <video ref={video} playsInline muted />
          <span className="esq e1" /><span className="esq e2" /><span className="esq e3" /><span className="esq e4" />
          {(estado === "leyendo" || estado === "otro") && <span className="escaner-linea" aria-hidden="true" />}
          {estado === "abriendo" && <p className="escaner-aviso">Abriendo la cámara…</p>}
          {estado === "error" && <p className="escaner-aviso error">{error}</p>}
        </div>
        <p className="escaner-ayuda" aria-live="polite" hidden={estado === "error"}>
          {estado === "otro" ? "Ese QR no es de una prenda Origin Crow. Apunta al de la etiqueta interior." : "Apunta la cámara al QR cosido en la etiqueta interior. Se lee solo."}
        </p>
        <button type="button" className="btn linea ancho" onClick={alCerrar}>ESCRIBIR EL CÓDIGO</button>
      </div>
    </div>
  );
}
