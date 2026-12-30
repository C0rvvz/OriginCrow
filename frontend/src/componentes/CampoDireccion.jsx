import { useEffect, useRef, useState } from "react";
import { CUADRANTES, LETRAS, OTRA, TIPOS_VIA, partirDireccion, unirDireccion } from "../lib/direccion";

/** Campo de dirección por partes con vista previa; las reglas del formato están en lib/direccion.js. */
const soloNumero = (v) => v.replace(/\D/g, "").slice(0, 3);

/**
 * conComplemento: muestra siempre el recuadro de apto/torre/barrio (en Pagar, que no tiene campos aparte).
 * Donde sí los hay (el perfil), solo aparece si la dirección guardada ya traía algo después de la placa.
 */
export default function CampoDireccion({ id, value, onChange, invalido, describedBy, conComplemento = false }) {
  const [p, setP] = useState(() => partirDireccion(value));
  const emitido = useRef(value || "");
  // si la dirección cambia desde afuera (por ejemplo, al elegir una dirección guardada), se vuelve a partir
  useEffect(() => {
    if ((value || "") !== emitido.current) { emitido.current = value || ""; setP(partirDireccion(value)); }
  }, [value]);

  const poner = (cambios) => {
    const n = { ...p, ...cambios };
    setP(n);
    const texto = unirDireccion(n);
    emitido.current = texto;
    onChange(texto);
  };
  const otra = p.tipo === OTRA;
  const falta = (k) => invalido && !otra && !p[k];
  const aria = (k) => ({ "aria-invalid": falta(k) || undefined, "aria-describedby": describedBy });

  return (
    <div className="campo-dir" role="group" aria-label="Dirección">
      <div className="dir-fila">
        <label className="dir-parte dir-tipo"><small>Tipo de vía</small>
          <select id={id} value={p.tipo} onChange={(e) => poner({ tipo: e.target.value })}>
            {TIPOS_VIA.map((t) => <option key={t}>{t}</option>)}
            <option value={OTRA}>Otra (vereda, finca, manzana…)</option>
          </select>
        </label>
        {!otra && (
          <>
            <label className="dir-parte dir-num"><small>Número</small>
              <input inputMode="numeric" placeholder="10" value={p.num} onChange={(e) => poner({ num: soloNumero(e.target.value) })} {...aria("num")} />
            </label>
            <label className="dir-parte dir-letra"><small>Letra</small>
              <select value={p.letra} onChange={(e) => poner({ letra: e.target.value })} aria-label="Letra de la vía (opcional)">
                <option value="">—</option>{LETRAS.map((l) => <option key={l}>{l}</option>)}
              </select>
            </label>
            <label className={"dir-bis" + (p.bis ? " activo" : "")} title="Bis: la vía queda entre dos números. Ejemplo: la Calle 10 Bis está entre la Calle 10 y la Calle 11.">
              <input type="checkbox" checked={p.bis} onChange={(e) => poner({ bis: e.target.checked })} aria-describedby={id + "-bis-ayuda"} /> Bis
            </label>
            <label className="dir-parte dir-cuad"><small>Cuadrante</small>
              <select value={p.cuad} onChange={(e) => poner({ cuad: e.target.value })} aria-label="Cuadrante de la vía (opcional)">
                <option value="">—</option>{CUADRANTES.map((c) => <option key={c}>{c}</option>)}
              </select>
            </label>
          </>
        )}
      </div>
      {otra ? (
        <input className="dir-libre" placeholder="Vereda El Rosal, finca La Esperanza, km 5 vía a…" maxLength={160} value={p.libre} onChange={(e) => poner({ libre: e.target.value })} aria-label="Dirección" aria-invalid={invalido || undefined} aria-describedby={describedBy} />
      ) : (
        <div className="dir-fila">
          <span className="dir-signo" aria-hidden="true">#</span>
          <label className="dir-parte dir-num"><small>Cruce</small>
            <input inputMode="numeric" placeholder="20" value={p.cruce} onChange={(e) => poner({ cruce: soloNumero(e.target.value) })} aria-label="Número de la vía que cruza" {...aria("cruce")} />
          </label>
          <label className="dir-parte dir-letra"><small>Letra</small>
            <select value={p.letraC} onChange={(e) => poner({ letraC: e.target.value })} aria-label="Letra del cruce (opcional)">
              <option value="">—</option>{LETRAS.map((l) => <option key={l}>{l}</option>)}
            </select>
          </label>
          <span className="dir-signo" aria-hidden="true">-</span>
          <label className="dir-parte dir-num"><small>Placa</small>
            <input inputMode="numeric" placeholder="30" value={p.placa} onChange={(e) => poner({ placa: soloNumero(e.target.value) })} aria-label="Número de placa" {...aria("placa")} />
          </label>
          <label className="dir-parte dir-cuad"><small>Cuadrante</small>
            <select value={p.cuadC} onChange={(e) => poner({ cuadC: e.target.value })} aria-label="Cuadrante del cruce (opcional)">
              <option value="">—</option>{CUADRANTES.map((c) => <option key={c}>{c}</option>)}
            </select>
          </label>
        </div>
      )}
      {!otra && (conComplemento || p.extra) && (
        <label className="dir-parte dir-extra"><small>Complemento (opcional)</small>
          <input placeholder="Apto, torre, conjunto o barrio" maxLength={120} value={p.extra || ""} onChange={(e) => poner({ extra: e.target.value })} aria-describedby={describedBy} />
        </label>
      )}
      {!otra && (
        <details className="dir-ayuda">
          <summary>¿Qué es Bis, letra y cuadrante?</summary>
          <ul id={id + "-bis-ayuda"}>
            <li><b>Bis:</b> la vía queda entre dos números. La Calle 10 Bis está entre la Calle 10 y la Calle 11. Márcalo solo si aparece en tu dirección.</li>
            <li><b>Letra:</b> la que va pegada al número, como en Calle 10<b>A</b> o # 20<b>B</b>.</li>
            <li><b>Cuadrante:</b> Sur, Este, Norte u Oeste, si tu dirección lo dice (por ejemplo, Calle 5 <b>Sur</b>).</li>
          </ul>
        </details>
      )}
      {!otra && <p className="dir-vista" aria-live="polite">{unirDireccion(p) || "Ejemplo: Calle 10A Bis Sur # 20B - 30"}</p>}
    </div>
  );
}
