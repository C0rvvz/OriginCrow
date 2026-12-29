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
