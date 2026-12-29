import { Link } from "react-router-dom";
import PaginaLegal, { Dato } from "../componentes/PaginaLegal";
import { EMPRESA, falta } from "../lib/empresa";

export default function UsoIA() {
  const e = EMPRESA;
  const correo = falta(e.correo) ? <Dato v="" /> : <a href={"mailto:" + e.correo}>{e.correo}</a>;
  const secciones = [
    {
      id: "imagenes", titulo: "Fotos de las prendas",
      contenido: (
        <>
          <p>
            Algunas fotos de producto y de campaña de {e.nombreComercial} se crearon o editaron con herramientas de inteligencia artificial
            a partir de nuestros diseños: por ejemplo, para mostrar una prenda colgada, sobre un fondo limpio o en una escena.
          </p>
          <p>
            Cuidamos que el diseño, el estampado, los colores y los detalles correspondan a la prenda que recibes. Pueden variar un poco la textura,
            la caída de la tela, la luz o el fondo, como pasa también con cualquier foto según la pantalla.
          </p>
        </>
      ),
    },
    {
      id: "si-no-coincide", titulo: "Si lo que recibes no coincide",
      contenido: (
        <p>
          Si tu prenda no corresponde a lo que mostramos, tienes derecho a cambiarla o devolverla según la sección de{" "}
          <Link to="/terminos#cambios">cambios, devoluciones y garantías</Link>. Escríbenos a {correo} o por el chat de la tienda.
        </p>
      ),
    },
    {
      id: "chat", titulo: "El asistente del chat",
      contenido: (
        <p>
          El chat de la tienda responde de forma automática con información de las prendas, tallas, envíos y cambios. No es una persona.
          Cuando nos escribes una PQRS o algo que el asistente no resuelve, te contesta alguien de nuestro equipo.
        </p>
      ),
    },
    {
      id: "decisiones", titulo: "Lo que no hacemos con IA",
      contenido: (
        <p>
          No usamos inteligencia artificial para decidir sobre tus pedidos, pagos, cambios ni precios, y no la usamos para tomar decisiones sobre tus
          datos personales. El tratamiento de tus datos sigue la <Link to="/privacidad">política de privacidad</Link>.
        </p>
      ),
    },
  ];
  return (
    <PaginaLegal
      titulo="Uso de inteligencia artificial"
      bajada={<>Cómo y dónde usamos IA en esta tienda. Última actualización: <Dato v={e.actualizada} />.</>}
      secciones={secciones}
    />
  );
}
