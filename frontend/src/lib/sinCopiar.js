/* Campos de contraseña: no dejan copiar, cortar, pegar, arrastrar ni abrir el menú contextual
 * (igual que en los inicios de sesión de SaludYA y El Rincón Dulce). */
const bloquear = (e) => e.preventDefault();
export const sinCopiar = {
  onCopy: bloquear,
  onCut: bloquear,
  onPaste: bloquear,
  onDrop: bloquear,
  onDragStart: bloquear,
  onContextMenu: bloquear,
  className: "sin-copiar",
};

/* Pantallas de acceso completas (iniciar sesión, crear cuenta, recuperar, verificar correo,
 * panel del equipo): nada se puede copiar, cortar, pegar, arrastrar ni soltar, sin menú
 * contextual, sin seleccionar textos y sin que el traductor del navegador reescriba el formulario. */
export const zonaSegura = {
  onCopy: bloquear,
  onCut: bloquear,
  onPaste: bloquear,
  onDrop: bloquear,
  onDragStart: bloquear,
  onContextMenu: bloquear,
  translate: "no",
  "data-zona-segura": "",
};

/* Correo y nombre: sin autocorrector ni mayúscula automática que cambien lo que se escribe. */
export const sinAutocorregir = { spellCheck: false, autoCorrect: "off", autoCapitalize: "none" };
