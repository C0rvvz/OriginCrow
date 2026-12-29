import { useState } from "react";
import { CIUDADES } from "../lib/colombia";

const OTRA = "__otra";

/**
 * Desplegable con las ciudades principales de Colombia y la opción "Otra ciudad o municipio", que abre un campo
 * para escribirla. Si se pasa `departamento`, solo muestra las ciudades de ese departamento.
 * Una ciudad que no está en la lista (por ejemplo, de una dirección guardada) se muestra en el campo de "Otra".
 */
export default function SelectorCiudad({ id, value, onChange, departamento, invalido, describedBy }) {
  const lista = departamento ? CIUDADES.filter(([, d]) => d === departamento) : CIUDADES;
  const enLista = lista.some(([c]) => c === value);
  const [otra, setOtra] = useState(!!value && !enLista);
  const escribiendo = otra || (!!value && !enLista);

  const elegir = (e) => {
    const v = e.target.value;
    if (v === OTRA) { setOtra(true); onChange(""); }
    else { setOtra(false); onChange(v); }
  };

  return (
    <div className="selector-ciudad">
      <select id={id} value={escribiendo ? OTRA : value || ""} onChange={elegir} aria-invalid={invalido && !escribiendo} aria-describedby={describedBy}>
        <option value="" disabled>Elige la ciudad</option>
        {lista.map(([c, d]) => <option key={c + d} value={c}>{departamento ? c : `${c}, ${d}`}</option>)}
        <option value={OTRA}>Otra ciudad o municipio</option>
      </select>
      {escribiendo && (
        <input
          id={id + "-otra"}
          type="text"
          autoComplete="address-level2"
          maxLength={80}
          placeholder="Escribe la ciudad o municipio"
          value={value}
          onChange={(e) => onChange(e.target.value)}
          aria-label="Ciudad o municipio"
          aria-invalid={invalido}
          aria-describedby={describedBy}
          autoFocus={otra && !value}
        />
      )}
    </div>
  );
}
