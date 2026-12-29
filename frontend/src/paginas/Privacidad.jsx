import { useEffect } from "react";
import { Link, useLocation } from "react-router-dom";
import { irSuave } from "../lib/desplazar";
import Marco from "../componentes/Marco";
import { EMPRESA, SIC_URL, falta } from "../lib/empresa";

/** Un dato de la empresa; si todavía no está lleno, se ve marcado para que no pase desapercibido. */
function Dato({ v }) {
  return falta(v) ? <span className="legal-falta">por definir</span> : <>{v}</>;
}

const SECCIONES = [
  ["responsable", "Quién cuida tus datos"],
  ["datos", "Qué datos guardamos"],
  ["para-que", "Para qué los usamos"],
  ["navegador", "Lo que guarda tu navegador"],
  ["compartir", "Con quién los compartimos"],
  ["pagos", "Pagos seguros"],
  ["seguridad", "Cómo los protegemos"],
  ["derechos", "Tus derechos"],
  ["como", "Cómo ejercerlos"],
  ["menores", "Menores de edad"],
  ["tiempo", "Cuánto tiempo los guardamos"],
  ["cambios", "Cambios a esta política"],
];

export default function Privacidad() {
  const e = EMPRESA;
  const { hash } = useLocation();
  useEffect(() => {
    if (!hash) return undefined;
    const t = setTimeout(() => irSuave(decodeURIComponent(hash.slice(1))), 350);
    return () => clearTimeout(t);
  }, [hash]);
  return (
    <Marco>
      <article className="legal-pag wrap">
        <div className="legal-cab">
          <p className="sobre">LEGAL</p>
          <h1 className="titulo">Política de privacidad</h1>
          <p className="bajada">
            Cómo trata {e.nombreComercial} tus datos personales, según la Ley 1581 de 2012 y sus decretos reglamentarios.
            Última actualización: <Dato v={e.actualizada} />.
          </p>
        </div>

        <div className="legal-cuerpo">
          <nav className="legal-indice" aria-label="Contenido">
            <p>CONTENIDO</p>
            <ol>{SECCIONES.map(([id, t]) => <li key={id}><a href={"#" + id} onClick={(ev) => { ev.preventDefault(); irSuave(id); try { window.history.replaceState(window.history.state, "", "#" + id); } catch { /* nada */ } }}>{t}</a></li>)}</ol>
          </nav>

          <div className="legal-texto">
            <section id="responsable">
              <h2>1. Quién cuida tus datos</h2>
              <p>El responsable del tratamiento de tus datos personales es:</p>
              <dl className="legal-ficha">
                <div><dt>Responsable</dt><dd><Dato v={e.responsable} /></dd></div>
                <div><dt>NIT o cédula</dt><dd><Dato v={e.nit} /></dd></div>
                <div><dt>Dirección</dt><dd><Dato v={e.direccion} />{!falta(e.direccion) && e.ciudad ? `, ${e.ciudad}` : ""}</dd></div>
                <div><dt>Correo</dt><dd>{falta(e.correo) ? <Dato v="" /> : <a href={"mailto:" + e.correo}>{e.correo}</a>}</dd></div>
                <div><dt>Teléfono</dt><dd><Dato v={e.telefono} /></dd></div>
              </dl>
            </section>

            <section id="datos">
              <h2>2. Qué datos guardamos</h2>
              <p>Solo pedimos lo necesario para venderte, enviarte y garantizar tus prendas:</p>
              <ul>
                <li><b>Tu cuenta:</b> nombre, correo y contraseña. La contraseña se guarda cifrada: nadie del equipo puede leerla. Si quieres, también puedes agregar fecha de nacimiento, ciudad y foto de perfil.</li>
                <li><b>Tus pedidos:</b> nombre de quien recibe, teléfono, dirección, ciudad, notas de entrega, las prendas que compraste y el estado del pago.</li>
                <li><b>Tus prendas:</b> cada prenda tiene un QR único. Cuando la vinculas a tu cuenta, guardamos que es tuya. Si escaneas un QR con la sesión iniciada, guardamos la fecha y el resultado en tu historial.</li>
                <li><b>Novedades:</b> tu correo, solo si te suscribes. Puedes darte de baja cuando quieras.</li>
                <li><b>Conversaciones:</b> el cuervo del chat responde desde tu navegador y no envía lo que escribes a nuestros servidores. Si eliges hablar con alguien, la conversación sigue por WhatsApp y queda sujeta también a las condiciones de esa aplicación.</li>
              </ul>
              <p>No te pedimos datos sensibles (como origen étnico, salud o creencias) ni los necesitamos para comprar.</p>
            </section>

            <section id="para-que">
              <h2>3. Para qué los usamos</h2>
              <ul>
                <li>Crear y manejar tu cuenta e iniciar sesión.</li>
                <li>Procesar tus pedidos, apartar tus prendas mientras pagas, despacharlas y avisarte en qué van.</li>
                <li>Verificar que una prenda es original y registrar quién es su dueño.</li>
                <li>Atender tus preguntas, cambios, garantías, peticiones, quejas y reclamos.</li>
                <li>Enviarte novedades y lanzamientos, solo si lo autorizaste.</li>
                <li>Cumplir obligaciones legales, contables y tributarias, como la facturación.</li>
                <li>Proteger la tienda contra fraudes y abusos.</li>
              </ul>
              <p>No vendemos ni alquilamos tus datos.</p>
            </section>

            <section id="navegador">
              <h2>4. Lo que guarda tu navegador</h2>
              <p>Para que la tienda funcione, tu navegador guarda algunos datos en tu propio dispositivo: tu bolsa de compras, el cupón que aplicaste, tu sesión iniciada y si ya viste la animación de entrada o el saludo del chat, y lo que elegiste en el aviso de cookies. Hoy no usamos cookies de publicidad ni rastreadores de terceros. Si más adelante agregamos herramientas para medir visitas o el resultado de campañas (por ejemplo, de Meta o Google), solo se cargarán si las aceptas en ese aviso, y puedes cambiar tu elección cuando quieras desde el enlace «Preferencias de cookies» al pie de la tienda.</p>
              <p>Las fuentes tipográficas se cargan desde Google Fonts, así que tu navegador se conecta a Google para descargarlas.</p>
            </section>

            <section id="compartir">
              <h2>5. Con quién los compartimos</h2>
              <p>Solo con quienes necesitamos para cumplirte, y solo lo indispensable:</p>
              <ul>
                <li><b>Transportadoras:</b> nombre, teléfono y dirección para entregar tu pedido.</li>
                <li><b>Pasarela de pagos:</b> los datos del pedido necesarios para cobrarlo.</li>
                <li><b>Proveedores de infraestructura:</b> el servicio de red y hosting por el que pasa el tráfico de la tienda (por ejemplo, Cloudflare).</li>
                <li><b>Autoridades:</b> cuando una ley o una orden de autoridad competente lo exija.</li>
              </ul>
            </section>

            <section id="pagos">
              <h2>6. Pagos seguros</h2>
              <p>Cuando pagues en línea, el cobro se hace a través de una pasarela de pagos certificada. {e.nombreComercial} no recibe, no ve y no guarda los números de tu tarjeta ni las claves de tu banco.</p>
            </section>

            <section id="seguridad">
              <h2>7. Cómo los protegemos</h2>
              <ul>
                <li>Toda la comunicación con la tienda viaja cifrada (HTTPS).</li>
                <li>Las contraseñas se guardan cifradas y nunca en texto plano.</li>
                <li>Dentro del equipo, cada persona solo ve lo que su rol necesita (ventas, producción, calidad o administración).</li>
                <li>Limitamos los intentos repetidos de inicio de sesión y de pedidos para frenar abusos.</li>
              </ul>
            </section>

            <section id="derechos">
              <h2>8. Tus derechos</h2>
              <p>Como titular de tus datos puedes, en cualquier momento y de forma gratuita:</p>
              <ul>
                <li>Conocer, actualizar y corregir tus datos.</li>
                <li>Pedir prueba de la autorización que nos diste.</li>
                <li>Saber para qué hemos usado tus datos.</li>
                <li>Revocar tu autorización o pedir que borremos tus datos, cuando no tengamos un deber legal o contractual de conservarlos.</li>
                <li>Presentar quejas ante la <a href={SIC_URL} target="_blank" rel="noopener noreferrer">Superintendencia de Industria y Comercio</a> si consideras que tratamos mal tus datos, después de haber hecho tu solicitud ante nosotros.</li>
              </ul>
            </section>

            <section id="como">
              <h2>9. Cómo ejercerlos</h2>
              <p>
                Escríbenos a {falta(e.correo) ? <Dato v="" /> : <a href={"mailto:" + e.correo}>{e.correo}</a>} con tu nombre, el correo de tu cuenta y lo que necesitas.
                Muchas cosas las puedes hacer tú mismo desde <Link to="/cuenta">Mi cuenta</Link>, al instante:
              </p>
              <ul>
                <li><b>Ver y corregir tus datos:</b> pestaña «Mis datos».</li>
                <li><b>Quitar la autorización para novedades:</b> «Mis datos», sección Novedades.</li>
                <li><b>Descargar una copia de tus datos:</b> pestaña «Privacidad».</li>
                <li><b>Eliminar tu cuenta y tus datos:</b> pestaña «Privacidad». Conservamos solo el valor y las prendas de tus compras, sin datos tuyos, porque la ley nos pide guardar las facturas; el registro de seguridad se borra solo a los 90 días.</li>
              </ul>
              <p>Para todo lo demás:</p>
              <ul>
                <li><b>Consultas</b> (saber qué datos tenemos y cómo los usamos): respondemos en máximo 10 días hábiles. Si necesitamos más tiempo, te avisamos el motivo y respondemos en máximo 5 días hábiles más.</li>
                <li><b>Reclamos</b> (corregir, borrar, revocar o reportar un incumplimiento): respondemos en máximo 15 días hábiles. Si necesitamos más tiempo, te avisamos el motivo y respondemos en máximo 8 días hábiles más.</li>
              </ul>
            </section>

            <section id="menores">
              <h2>10. Menores de edad</h2>
              <p>Si eres menor de edad, necesitas que tu madre, padre o representante legal autorice el uso de tus datos y te acompañe al comprar. Tratamos los datos de menores respetando siempre sus derechos y su interés superior.</p>
            </section>

            <section id="tiempo">
              <h2>11. Cuánto tiempo los guardamos</h2>
              <p>Mientras tengas tu cuenta o mientras sean necesarios para las finalidades de esta política. Los datos de compras y facturas los conservamos el tiempo que exijan las normas contables y tributarias, aunque cierres tu cuenta.</p>
            </section>

            <section id="cambios">
              <h2>12. Cambios a esta política</h2>
              <p>Si cambiamos algo importante, lo publicaremos aquí con la nueva fecha y te avisaremos por correo o en la tienda antes de aplicarlo.</p>
              <p>Al crear tu cuenta o hacer un pedido, nos autorizas a tratar tus datos como se explica en esta política.</p>
            </section>
          </div>
        </div>
      </article>
    </Marco>
  );
}
