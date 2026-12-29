import { useEffect, useRef } from "react";
import { Link, useNavigate } from "react-router-dom";
import { Cabecera } from "../componentes/Marco";
import { montar404 } from "../componentes/perchero404";

/** 404: los números se cayeron del perchero; al colgarlos, vuelve a la tienda. */
export default function NoEncontrada() {
  const escena = useRef(null);
  const sacudir = useRef(null);
  const navegar = useNavigate();

  useEffect(() => {
    let salida;
    const detener = montar404(escena.current, {
      botonSacudir: sacudir.current,
      alListo: () => { salida = setTimeout(() => navegar("/"), 1800); },
    });
    return () => { detener(); clearTimeout(salida); };
  }, [navegar]);

  return (
    <div className="marco marco-oscuro">
      <Cabecera />
      <section className="e404" aria-labelledby="t404">
        <div className="wrap texto">
          <div>
            <div className="sobre">ERROR 404 · PÁGINA NO ENCONTRADA</div>
            <h1 id="t404">Esta página se cayó del <em>perchero</em></h1>
            <p>Sacude la pantalla (arrastra rápido de lado a lado) o cuelga cada número en su gancho para volver a la tienda.</p>
            <div className="acciones">
              <button className="btn btn-oscuro" ref={sacudir}>SACUDIR</button>
              <Link className="btn claro" to="/">VOLVER A LA TIENDA</Link>
            </div>
          </div>
        </div>
        <div className="escena404" ref={escena} tabIndex={0} role="img" aria-label="Los números 4, 0 y 4 tirados en el piso debajo de un perchero con tres ganchos vacíos y un cuervo en la barra">
          <canvas />
          <div className="estado404" aria-live="polite">Agarra un número y cuélgalo · o sacude</div>
        </div>
      </section>
    </div>
  );
}
