import { useState } from "react";
import { sinCopiar } from "../lib/sinCopiar";

const Ojo = ({ tachado }) => (
  <svg viewBox="0 0 24 24" aria-hidden="true">
    <path d="M2.5 12S6 5.5 12 5.5 21.5 12 21.5 12 18 18.5 12 18.5 2.5 12 2.5 12Z" />
    <circle cx="12" cy="12" r="3.2" />
    {tachado && <path d="M4 4l16 16" />}
  </svg>
);

/** Campo de contraseña con botón para mostrarla u ocultarla. No deja copiar ni pegar. */
export default function CampoClave({ id, etiqueta, valor, alCambiar, autoComplete, error, ayuda, extra }) {
  const [ver, setVer] = useState(false);
  return (
    <div className={"campo" + (error ? " con-error" : "")}>
      <div className="campo-cab"><label htmlFor={id}>{etiqueta}</label>{extra}</div>
      <div className="clave-caja">
        <input {...sinCopiar} id={id} type={ver ? "text" : "password"} autoComplete={autoComplete} value={valor} onChange={alCambiar}
          aria-invalid={!!error} aria-describedby={"e-" + id} />
        <button type="button" className="clave-ver" onClick={() => setVer((v) => !v)}
          aria-label={ver ? "Ocultar contraseña" : "Mostrar contraseña"} aria-pressed={ver}>
          <Ojo tachado={ver} />
        </button>
      </div>
      <small id={"e-" + id}>{error || ayuda}</small>
    </div>
  );
}
