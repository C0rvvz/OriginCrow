import { Link } from "react-router-dom";
import PaginaLegal, { Dato } from "../componentes/PaginaLegal";
import { EMPRESA, SIC_URL, falta } from "../lib/empresa";

export default function AvisoLegal() {
  const e = EMPRESA;
  const correo = falta(e.correo) ? <Dato v="" /> : <a href={"mailto:" + e.correo}>{e.correo}</a>;
  const secciones = [
    {
      id: "titular", titulo: "Quién está detrás de esta tienda",
      contenido: (
        <>
          <p>Este sitio web pertenece a {e.nombreComercial} y es operado por:</p>
          <dl className="legal-ficha">
            <div><dt>Responsable</dt><dd><Dato v={e.responsable} /></dd></div>
            <div><dt>NIT o cédula</dt><dd><Dato v={e.nit} /></dd></div>
            {!falta(e.matricula) && <div><dt>Matrícula mercantil</dt><dd>{e.matricula}</dd></div>}
            <div><dt>Dirección de notificaciones</dt><dd><Dato v={e.direccion} />{!falta(e.direccion) && e.ciudad ? `, ${e.ciudad}` : ""}</dd></div>
            <div><dt>Correo</dt><dd>{correo}</dd></div>
            <div><dt>Teléfono</dt><dd><Dato v={e.telefono} /></dd></div>
          </dl>
        </>
      ),
    },
    {
      id: "objeto", titulo: "Para qué es este sitio",
      contenido: (
        <p>
          Aquí mostramos y vendemos las prendas de {e.nombreComercial}, permitimos verificar su autenticidad con el QR de cada una
          y que cada comprador la registre a su nombre. Las compras se rigen por los <Link to="/terminos">términos y condiciones</Link> y
          el uso de tus datos por la <Link to="/privacidad">política de privacidad</Link>.
        </p>
      ),
    },
    {
      id: "uso", titulo: "Uso del sitio",
      contenido: (
        <>
          <p>Al navegar este sitio te comprometes a usarlo de buena fe. No está permitido:</p>
          <ul>
            <li>Intentar entrar a cuentas ajenas, al panel interno o a zonas del sitio sin autorización.</li>
            <li>Copiar, falsificar o reutilizar códigos QR de las prendas, o intentar registrar como tuya una prenda que no compraste.</li>
            <li>Sobrecargar el sitio, usar programas automáticos para extraer información o interferir con su funcionamiento.</li>
            <li>Publicar o enviar contenido ilegal, ofensivo o que viole derechos de otras personas.</li>
          </ul>
          <p>Podemos suspender o bloquear el acceso a quien incumpla estas reglas.</p>
        </>
      ),
    },
    {
      id: "propiedad", titulo: "Propiedad intelectual",
      contenido: (
        <>
          <p>
            La marca {e.nombreComercial}, el cuervo, los logos, los diseños de las prendas, las fotografías, los textos y el código de este sitio
            pertenecen a {e.nombreComercial} o se usan con autorización de sus dueños, y están protegidos por las normas de propiedad intelectual de Colombia.
          </p>
          <p>
            No puedes copiarlos, modificarlos, venderlos ni usarlos para fines comerciales sin autorización escrita. Sí puedes compartir enlaces a la tienda
            y publicar fotos tuyas usando tus prendas.
          </p>
        </>
      ),
    },
    {
      id: "contenido", titulo: "Información del sitio",
      contenido: (
        <p>
          Procuramos que las fotos, precios, tallas y disponibilidad estén siempre al día y reflejen lo más fielmente posible cada prenda.
          El color puede verse un poco distinto según la pantalla. Si encuentras un error, escríbenos a {correo} y lo corregimos.
        </p>
      ),
    },
    {
      id: "disponibilidad", titulo: "Disponibilidad del servicio",
      contenido: (
        <p>
          Trabajamos para que la tienda esté siempre en línea, pero puede haber pausas por mantenimiento o fallas de internet, del hosting o de terceros
          que no dependen de nosotros. Si una falla afecta un pedido o un pago, te ayudamos a resolverlo.
        </p>
      ),
    },
    {
      id: "enlaces", titulo: "Enlaces a otros sitios",
      contenido: (
        <p>
          El sitio tiene enlaces a servicios de terceros, como WhatsApp, redes sociales, la pasarela de pagos o la Superintendencia de Industria y Comercio.
          Esos sitios tienen sus propias condiciones y políticas, y no somos responsables de su contenido.
        </p>
      ),
    },
    {
      id: "ley", titulo: "Ley aplicable y autoridad",
      contenido: (
        <p>
          Este sitio y las compras que se hagan en él se rigen por las leyes de Colombia, en especial el Estatuto del Consumidor (Ley 1480 de 2011)
          y la Ley 1581 de 2012 de protección de datos. La autoridad de protección al consumidor es la{" "}
          <a href={SIC_URL} target="_blank" rel="noopener noreferrer">Superintendencia de Industria y Comercio</a>.
        </p>
      ),
    },
  ];
  return (
    <PaginaLegal
      titulo="Aviso legal"
      bajada={<>Quién es el responsable de este sitio y las reglas para usarlo. Última actualización: <Dato v={e.actualizada} />.</>}
      secciones={secciones}
    />
  );
}
