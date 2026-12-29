/* Datos legales de Origin Crow. Se muestran en la política de privacidad y en el pie de la tienda.
   Llénalos una sola vez aquí. Mientras un dato esté vacío, la página muestra "por definir" en su lugar. */
export const EMPRESA = {
  nombreComercial: "Origin Crow",
  // Nombre de la persona o empresa responsable de los datos (si aún no hay empresa, tu nombre completo)
  responsable: "",
  // NIT, o cédula si vendes como persona natural
  nit: "",
  direccion: "",
  ciudad: "Medellín, Antioquia",
  correo: "",
  telefono: "",
  // WhatsApp de atención, solo números y con el 57 adelante, por ejemplo "573001234567"
  whatsapp: "",
  // Matrícula mercantil en la Cámara de Comercio (si la tienes; si no, déjalo vacío y no se muestra)
  matricula: "",
  // Política comercial que ya muestra la tienda
  diasCambio: 30,
  envioGratisDesde: 250000,
  // Garantía por defectos de fabricación. Si no anuncias otro plazo, la ley (Ley 1480, art. 8) la fija en un año.
  garantia: "un (1) año",
  // Fecha en que publicas o cambias la política
  actualizada: "28 de diciembre de 2026",
};

// Autoridad de protección al consumidor en Colombia (Ley 1480 de 2011, art. 50, parágrafo)
export const SIC_URL = "https://www.sic.gov.co";

export const falta = (valor) => !valor || !String(valor).trim();

/** Muestra un número de WhatsApp como "300 123 4567". */
export const whatsappVisible = (n) => String(n).replace(/\D/g, "").replace(/^57/, "").replace(/^(\d{3})(\d{3})(\d{4})$/, "$1 $2 $3");
