/*
 * "Descargar mis datos" en PDF: un documento legible para el cliente (no un JSON técnico)
 * con su perfil, direcciones, pedidos, prendas, escaneos y la actividad de su cuenta.
 * jsPDF se carga solo al pedir la descarga, para no hacer más pesada la página.
 */
import { ESTADOS_PEDIDO, METODOS_PAGO, pesos, refPedido } from "./formato";
import { AJUSTES_GORRA, TALLAS_GORRA, TIPOS_DOCUMENTO } from "./colombia";
import { EVENTOS, navegador } from "./actividad";

const NEGRO = [11, 11, 12];
const LIMA = [200, 240, 60];
const CREMA = [245, 245, 243]; // filas alternas en gris muy claro
const GRIS = [107, 107, 104];
const BORDE = [226, 226, 223];
const MARGEN = 16;
const SIN = "Sin dato";

const RESULTADO_ESCANEO = { AUTENTICA: "Auténtica", INACTIVO: "QR inactivo", NO_ENCONTRADO: "No encontrada" };
const METODO = Object.fromEntries(METODOS_PAGO);

function fecha(valor, conHora = false) {
  if (!valor) return "";
  const d = new Date(valor);
  if (Number.isNaN(d.getTime())) return "";
  return d.toLocaleString("es-CO", {
    day: "numeric", month: "short", year: "numeric",
    ...(conHora ? { hour: "2-digit", minute: "2-digit" } : {}),
  });
}

const deLista = (lista, v) => (lista.find(([k]) => k === v) || [])[1] || "";
const siNo = (v) => (v ? "Sí" : "No");

function textoGorra(p) {
  const partes = [deLista(AJUSTES_GORRA, p.ajusteGorra), deLista(TALLAS_GORRA, p.tallaGorra)].filter(Boolean);
  return partes.join(" · ");
}

/** La imagen del cuervo (webp) pasada a PNG, que es lo que jsPDF entiende. */
function cargarPng(src) {
  return new Promise((resolve) => {
    const img = new Image();
    img.onload = () => {
      const c = document.createElement("canvas");
      c.width = img.naturalWidth;
      c.height = img.naturalHeight;
      c.getContext("2d").drawImage(img, 0, 0);
      resolve({ data: c.toDataURL("image/png"), w: img.naturalWidth, h: img.naturalHeight });
    };
    img.onerror = () => resolve(null);
    img.src = src;
  });
}

export async function descargarPdfDatos({ datos, pedidos = [], prendas = [], escaneos = [] }) {
  const [{ jsPDF }, { autoTable }, cuervo] = await Promise.all([
    import("jspdf"),
    import("jspdf-autotable"),
    cargarPng("/img/cuervo-blanco.webp"),
  ]);
  const doc = new jsPDF({ unit: "mm", format: "a4" });
  const ancho = doc.internal.pageSize.getWidth();
  const alto = doc.internal.pageSize.getHeight();
  const p = datos.perfil || {};
  const generado = datos.generado || new Date().toISOString();

  // ---------- encabezado negro con el cuervo
  doc.setFillColor(...NEGRO);
  doc.rect(0, 0, ancho, 30, "F");
  if (cuervo) doc.addImage(cuervo.data, "PNG", MARGEN, 6, 16 * (cuervo.w / cuervo.h), 16);
  doc.setTextColor(255, 255, 255);
  doc.setFont("helvetica", "bolditalic");
  doc.setFontSize(19);
  doc.text("ORIGIN CROW", MARGEN + 19, 17);
  doc.setFont("helvetica", "normal");
  doc.setFontSize(8.5);
  doc.setTextColor(...LIMA);
  doc.text("TUS DATOS PERSONALES", ancho - MARGEN, 15.5, { align: "right" });
  doc.setTextColor(200, 200, 198);
  doc.text(fecha(generado, true), ancho - MARGEN, 20.5, { align: "right" });

  // ---------- saludo
  let y = 44;
  doc.setTextColor(...NEGRO);
  doc.setFont("helvetica", "bold");
  doc.setFontSize(20);
  doc.text(`Hola, ${p.nombre || "cliente"}`, MARGEN, y);
  y += 7;
  doc.setFont("helvetica", "normal");
  doc.setFontSize(10);
  doc.setTextColor(...GRIS);
  const intro = doc.splitTextToSize(
    `Este documento reúne los datos que Origin Crow guarda sobre ti. Lo pediste el ${fecha(generado, true)} desde tu cuenta. `
    + "Si algo no está bien, puedes corregirlo en Mi cuenta > Mis datos, o eliminar tu cuenta en Privacidad.",
    ancho - MARGEN * 2,
  );
  doc.text(intro, MARGEN, y);
  y += intro.length * 4.6 + 6;

  // ---------- utilidades de secciones y tablas
  const asegurar = (espacio) => {
    if (y + espacio > alto - 22) { doc.addPage(); y = 22; }
  };
  const titulo = (texto, cuenta) => {
    asegurar(24);
    doc.setFont("helvetica", "bold");
    doc.setFontSize(12.5);
    const t = texto.toUpperCase();
    const w = doc.getTextWidth(t);
    doc.setFillColor(...LIMA);
    doc.rect(MARGEN - 1, y - 2.2, w + 2, 3.4, "F"); // subrayado lima, como en la página
    doc.setTextColor(...NEGRO);
    doc.text(t, MARGEN, y);
    if (cuenta != null) {
      doc.setFont("helvetica", "normal");
      doc.setFontSize(9);
      doc.setTextColor(...GRIS);
      doc.text(cuenta === 1 ? "1 registro" : `${cuenta} registros`, MARGEN + w + 5, y);
    }
    y += 5;
  };
  const vacio = (texto) => {
    doc.setFont("helvetica", "italic");
    doc.setFontSize(10);
    doc.setTextColor(...GRIS);
    doc.text(texto, MARGEN, y + 3);
    y += 13;
  };
  const tabla = (opciones) => {
    autoTable(doc, {
      startY: y,
      margin: { left: MARGEN, right: MARGEN, top: 22, bottom: 22 },
      theme: "grid",
      styles: { font: "helvetica", fontSize: 9, cellPadding: 2.6, textColor: NEGRO, lineColor: BORDE, lineWidth: 0.2, overflow: "linebreak", valign: "top" },
      headStyles: { fillColor: NEGRO, textColor: [255, 255, 255], fontStyle: "bold", fontSize: 8.5 },
      alternateRowStyles: { fillColor: CREMA },
      ...opciones,
    });
    y = doc.lastAutoTable.finalY + 10;
  };
  const fichas = (filas) => tabla({
    theme: "plain",
    body: filas.map(([k, v]) => [k, v || SIN]),
    styles: { font: "helvetica", fontSize: 10, cellPadding: { top: 2.2, bottom: 2.2, left: 0, right: 3 }, textColor: NEGRO },
    columnStyles: { 0: { cellWidth: 52, textColor: GRIS }, 1: { fontStyle: "bold" } },
    didParseCell: (c) => { if (c.section === "body" && c.cell.raw === SIN) c.cell.styles.textColor = [168, 168, 165]; },
    didDrawCell: (c) => {
      if (c.section === "body" && c.column.index === 1) {
        doc.setDrawColor(...BORDE);
        doc.setLineWidth(0.2);
        doc.line(MARGEN, c.cell.y + c.cell.height, ancho - MARGEN, c.cell.y + c.cell.height);
      }
    },
  });

  // ---------- perfil
  titulo("Tu perfil");
  const documento = p.numeroDocumento ? `${deLista(TIPOS_DOCUMENTO, p.tipoDocumento) || p.tipoDocumento || ""} ${p.numeroDocumento}`.trim() : "";
  fichas([
    ["Nombre", p.nombre],
    ["Correo", p.correo],
    ["Celular", p.telefono],
    ["Fecha de nacimiento", fecha(p.fechaNacimiento)],
    ["Documento", documento],
    ["Talla camisetas y buzos", p.tallaSuperior],
    ["Gorras y buckets", textoGorra(p)],
    ["Talla de pantalón", p.tallaInferior],
    ["Novedades por correo", siNo(p.novedadesCorreo)],
    ["Novedades por WhatsApp", siNo(p.novedadesWhatsapp)],
    ["Cliente desde", fecha(p.fechaRegistro)],
  ]);

  // ---------- direcciones
  const dirs = datos.direcciones || [];
  titulo("Direcciones guardadas", dirs.length);
  if (!dirs.length) vacio("No tienes direcciones guardadas.");
  else tabla({
    head: [["Nombre", "Dirección", "Quién recibe", "Indicaciones"]],
    body: dirs.map((d) => [
      d.alias + (d.predeterminada ? "\n(por defecto)" : ""),
      [d.direccion, d.detalle, d.barrio, [d.ciudad, d.departamento].filter(Boolean).join(", ")].filter(Boolean).join("\n"),
      [d.destinatario, d.telefono].filter(Boolean).join("\n"),
      d.indicaciones || "",
    ]),
    columnStyles: { 0: { cellWidth: 30, fontStyle: "bold" }, 2: { cellWidth: 38 } },
  });

  // ---------- pedidos
  titulo("Tus pedidos", pedidos.length);
  if (!pedidos.length) vacio("Aún no tienes pedidos.");
  else tabla({
    head: [["Referencia", "Fecha", "Estado", "Prendas", "Pago", "Total"]],
    body: pedidos.map((o) => [
      refPedido(o),
      fecha(o.fechaCreacion),
      (ESTADOS_PEDIDO[o.estado] || { texto: o.estado }).texto + (o.numeroGuia ? `\nGuía ${o.numeroGuia}` : ""),
      (o.items || []).map((i) => [i.nombreProducto, i.talla, i.color].filter(Boolean).join(" · ")).join("\n"),
      METODO[o.metodoPago] || o.metodoPago || "",
      pesos(o.total),
    ]),
    columnStyles: { 0: { cellWidth: 27, fontStyle: "bold" }, 1: { cellWidth: 22 }, 2: { cellWidth: 28 }, 4: { cellWidth: 20 }, 5: { cellWidth: 24, halign: "right", fontStyle: "bold" } },
  });

  // ---------- prendas vinculadas
  titulo("Prendas a tu nombre", prendas.length);
  if (!prendas.length) vacio("Aún no tienes prendas vinculadas.");
  else tabla({
    head: [["Prenda", "Talla", "Color", "Edición", "Vinculada"]],
    body: prendas.map((g) => [
      g.productoNombre || "",
      g.talla || "",
      g.color || "",
      g.numeroEdicion ? `${g.numeroEdicion}${g.limiteUnidades ? ` de ${g.limiteUnidades}` : ""}` : "",
      fecha(g.fechaVinculacion),
    ]),
    columnStyles: { 0: { fontStyle: "bold" }, 1: { cellWidth: 16 }, 3: { cellWidth: 22 }, 4: { cellWidth: 28 } },
  });

  // ---------- escaneos
  titulo("Prendas que escaneaste", escaneos.length);
  if (!escaneos.length) vacio("No has escaneado prendas con tu sesión.");
  else tabla({
    head: [["Fecha", "Prenda", "Resultado", "¿A tu nombre?"]],
    body: escaneos.map((s) => [fecha(s.fecha, true), s.productoNombre || "", RESULTADO_ESCANEO[s.resultado] || s.resultado || "", siNo(s.esMia)]),
    columnStyles: { 0: { cellWidth: 38 }, 2: { cellWidth: 28 }, 3: { cellWidth: 26 } },
  });

  // ---------- actividad
  const act = datos.actividadDeSeguridad || [];
  titulo("Actividad de tu cuenta", act.length);
  // la actividad se guarda 90 días y en la descarga van solo los eventos más recientes
  doc.setFont("helvetica", "normal");
  doc.setFontSize(9);
  doc.setTextColor(...GRIS);
  doc.text("Se muestran los últimos 50 eventos. Guardamos la actividad 90 días y luego se borra.", MARGEN, y + 1);
  y += 6;
  if (!act.length) vacio("No hay actividad registrada.");
  else tabla({
    head: [["Fecha", "Qué pasó", "Dispositivo", "IP"]],
    body: act.map((a) => [fecha(a.fecha, true), EVENTOS[a.tipo] || (a.tipo || "").replace(/_/g, " ").toLowerCase(), navegador(a.navegador), a.ip || ""]),
    columnStyles: { 0: { cellWidth: 38 }, 3: { cellWidth: 26 } },
  });

  // ---------- pie en todas las páginas
  const paginas = doc.getNumberOfPages();
  for (let i = 1; i <= paginas; i++) {
    doc.setPage(i);
    doc.setDrawColor(...BORDE);
    doc.setLineWidth(0.3);
    doc.line(MARGEN, alto - 14, ancho - MARGEN, alto - 14);
    doc.setFont("helvetica", "normal");
    doc.setFontSize(7.5);
    doc.setTextColor(...GRIS);
    doc.text("Origin Crow · Documento generado a solicitud del titular de los datos (Ley 1581 de 2012). Es personal: no lo compartas.", MARGEN, alto - 9);
    doc.text(`Página ${i} de ${paginas}`, ancho - MARGEN, alto - 9, { align: "right" });
  }

  doc.save(`mis-datos-origin-crow-${new Date().toISOString().slice(0, 10)}.pdf`);
}
