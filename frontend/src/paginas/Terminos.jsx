import { Link } from "react-router-dom";
import PaginaLegal, { Dato } from "../componentes/PaginaLegal";
import { EMPRESA, SIC_URL, falta } from "../lib/empresa";

const pesos = (n) => "$" + Number(n).toLocaleString("es-CO");

export default function Terminos() {
  const e = EMPRESA;
  const correo = falta(e.correo) ? <Dato v="" /> : <a href={"mailto:" + e.correo}>{e.correo}</a>;
  const secciones = [
    {
      id: "aceptacion", titulo: "Antes de comprar",
      contenido: (
        <>
          <p>
            Estos términos explican cómo funcionan las compras en la tienda en línea de {e.nombreComercial}, operada por <Dato v={e.responsable} /> (NIT o
            cédula <Dato v={e.nit} />). Los datos completos de contacto están en el <Link to="/aviso-legal">aviso legal</Link>.
          </p>
          <p>Al crear tu cuenta o hacer un pedido aceptas estos términos. Te recomendamos leerlos antes de pagar.</p>
        </>
      ),
    },
    {
      id: "cuenta", titulo: "Tu cuenta",
      contenido: (
        <ul>
          <li>Para pagar necesitas una cuenta. Debes ser mayor de edad o comprar con autorización de tu madre, padre o representante legal.</li>
          <li>Los datos que nos des deben ser reales y estar actualizados, sobre todo los de entrega.</li>
          <li>Tu contraseña es personal. Si crees que alguien más la conoce, cámbiala y avísanos.</li>
        </ul>
      ),
    },
    {
      id: "prendas", titulo: "Las prendas",
      contenido: (
        <ul>
          <li>Cada prenda es una pieza única y numerada, con un QR cosido en la etiqueta interior que prueba que es original.</li>
          <li>Las fotos muestran la prenda lo más fielmente posible; el color puede verse un poco distinto según tu pantalla.</li>
          <li>En cada ficha encuentras la tela, el corte y la guía de tallas con las medidas para que elijas bien.</li>
          <li>La disponibilidad cambia en tiempo real: una prenda solo es tuya cuando el pago queda aprobado.</li>
        </ul>
      ),
    },
    {
      id: "precios", titulo: "Precios, envío y cupones",
      contenido: (
        <ul>
          <li>Los precios están en pesos colombianos e incluyen los impuestos aplicables.</li>
          <li>El costo del envío se muestra antes de pagar. El envío es gratis en compras desde {pesos(e.envioGratisDesde)}.</li>
          <li>Antes de pagar ves el resumen completo del pedido: prendas, tallas, descuentos, envío y total.</li>
          <li>Se puede usar un cupón por pedido. Los cupones no se cambian por dinero y pueden tener fecha de vencimiento.</li>
        </ul>
      ),
    },
    {
      id: "pedido", titulo: "Cómo funciona un pedido",
      contenido: (
        <ol>
          <li>Eliges tus prendas y tallas y las agregas a la bolsa.</li>
          <li>Al continuar al pago, tus prendas quedan reservadas a tu nombre por 30 minutos. Si no pagas en ese tiempo, vuelven a la tienda.</li>
          <li>Pagas con el medio que prefieras entre los disponibles.</li>
          <li>Cuando el pago se aprueba, te confirmamos el pedido con su número, las prendas, el valor pagado y la dirección de entrega. Puedes seguirlo desde <Link to="/cuenta">Mi cuenta</Link>.</li>
        </ol>
      ),
    },
    {
      id: "pagos", titulo: "Pagos",
      contenido: (
        <>
          <p>
            Los pagos se procesan a través de una pasarela de pagos certificada. {e.nombreComercial} no recibe ni guarda los datos de tu tarjeta.
            Si el pago es rechazado, el pedido no se confirma y las prendas se liberan.
          </p>
          <p>
            <b>Reversión del pago:</b> si pagaste con tarjeta u otro medio electrónico y fuiste víctima de fraude, la compra no fue solicitada por ti,
            no recibiste el producto o llegó distinto o defectuoso, puedes pedir la reversión del pago a tu banco o emisor dentro de los 5 días hábiles
            siguientes a cuando te enteraste, y avisarnos a nosotros al mismo tiempo (Ley 1480 de 2011, art. 51).
          </p>
        </>
      ),
    },
    {
      id: "envios", titulo: "Envíos y entregas",
      contenido: (
        <ul>
          <li>Si pagas antes de las 2:00 p. m., despachamos ese mismo día; si no, al día hábil siguiente. La entrega tarda alrededor de 24 horas en el Valle de Aburrá y de 2 a 5 días hábiles en el resto de Colombia.</li>
          <li>Te enviamos el número de guía para que sigas tu paquete.</li>
          <li>En ningún caso la entrega superará 30 días calendario desde el día siguiente a tu compra. Si nos demoramos más o la prenda no está disponible, puedes cancelar el pedido y te devolvemos todo el dinero, sin descuentos, en máximo 15 días calendario.</li>
          <li>Si al recibir el paquete lo ves abierto o dañado, déjalo anotado con la transportadora y escríbenos.</li>
        </ul>
      ),
    },
    {
      id: "retracto", titulo: "Derecho de retracto",
      contenido: (
        <>
          <p>
            Puedes arrepentirte de tu compra dentro de los <b>5 días hábiles</b> siguientes a la entrega, sin tener que explicar por qué
            (Ley 1480 de 2011, art. 47). Para eso:
          </p>
          <ul>
            <li>Escríbenos a {correo} con el número de tu pedido.</li>
            <li>Devuelve la prenda sin uso, con la etiqueta y el QR intactos y en el mismo estado en que la recibiste.</li>
            <li>El costo del envío de la devolución corre por tu cuenta.</li>
          </ul>
          <p>Te devolvemos el dinero en máximo 15 días calendario desde que ejerces el retracto, por el mismo medio con el que pagaste.</p>
        </>
      ),
    },
    {
      id: "cambios", titulo: "Cambios de talla",
      contenido: (
        <p>
          Si la talla no te quedó, la cambias gratis dentro de los {e.diasCambio} días siguientes a la entrega, con la prenda sin uso y la etiqueta puesta,
          sujeto a que haya disponible otra pieza en la talla que necesitas. Escríbenos por el chat, por WhatsApp o a {correo}.
          Como cada prenda es numerada, al cambiarla recibes otra pieza con su propio número y QR.
        </p>
      ),
    },
    {
      id: "garantia", titulo: "Garantía",
      contenido: (
        <>
          <p>
            Todas las prendas tienen garantía de {e.garantia} desde la entrega por defectos de fabricación: costuras que se sueltan, fallas en la tela o en el
            estampado que no se deban al uso. Si tu prenda tiene un defecto, la reparamos, te la cambiamos por una igual o, si no es posible, te devolvemos el dinero.
          </p>
          <p>
            La garantía no cubre el desgaste normal ni los daños por no seguir las instrucciones de lavado de la etiqueta (por ejemplo, lavar con agua caliente,
            usar blanqueador o secadora), ni roturas por accidentes.
          </p>
        </>
      ),
    },
    {
      id: "qr", titulo: "El QR y el registro de tu prenda",
      contenido: (
        <ul>
          <li>Cualquier persona puede escanear el QR para comprobar que la prenda es original.</li>
          <li>Después de comprarla, puedes registrarla a tu nombre desde tu cuenta. Una prenda solo puede estar registrada a una cuenta a la vez.</li>
          <li>Si vendes o regalas tu prenda, escríbenos para pasar el registro a la nueva persona.</li>
          <li>Copiar o falsificar un QR, o intentar registrar una prenda que no es tuya, está prohibido y puede llevar al bloqueo de la cuenta.</li>
        </ul>
      ),
    },
    {
      id: "pqr", titulo: "Peticiones, quejas y reclamos",
      contenido: (
        <p>
          Puedes escribirnos a {correo}, por WhatsApp o por el chat de la tienda, con tu nombre y el número de tu pedido si lo tienes.
          Te respondemos en máximo 15 días hábiles. Si no quedas satisfecho con la respuesta, puedes acudir a la{" "}
          <a href={SIC_URL} target="_blank" rel="noopener noreferrer">Superintendencia de Industria y Comercio</a>.
        </p>
      ),
    },
    {
      id: "cambios-terminos", titulo: "Cambios a estos términos",
      contenido: (
        <p>
          Podemos actualizar estos términos; la nueva versión se publica aquí con su fecha. Tu pedido se rige siempre por los términos vigentes el día en que lo hiciste.
          En lo que no esté previsto aquí aplican las leyes de Colombia, en especial el Estatuto del Consumidor.
        </p>
      ),
    },
  ];
  return (
    <PaginaLegal
      titulo="Términos y condiciones"
      bajada={<>Las reglas de las compras en la tienda en línea: pedidos, pagos, envíos, retracto, cambios y garantía. Última actualización: <Dato v={e.actualizada} />.</>}
      secciones={secciones}
    />
  );
}
