# Origin Crow · Tienda (React + Vite)

```powershell
npm install
npm run dev        # http://localhost:5173 (reenvía /api al gateway en :8080)
npm run build      # versión para publicar en dist/
npm run cy:run     # pruebas Cypress (ver README de la raíz)
```

## Estructura

| Carpeta | Contenido |
|---|---|
| `src/paginas/` | Páginas: `Tienda`, `Cuenta`, `Pagar`, `Pedido`, `Verificar`, `NoEncontrada`, `Reportes` |
| `src/tienda/` | La tienda del prototipo aprobado: `marcado.html`, `tienda.css` y `motor.js` (animaciones, drop, perchero, vitrina, bolsa, chat). Recibe los productos y las acciones reales desde `Tienda.jsx` |
| `src/api/` | Cliente del API (`apiClient.js`, token y mensajes de error) y datos de la tienda (`tienda.js`) |
| `src/data/catalogo.js` | Fotos, textos y tallas iniciales de las 29 prendas (también lo usa el cargador del catálogo) |
| `src/contexto/` | Sesión del cliente |
| `src/lib/` | Bolsa compartida, sesión y formatos |
| `src/componentes/` | Encabezado y pie de las páginas internas, y el 404 del perchero |
| `public/img/` | Fotos de las prendas y del logo |

La bolsa guarda en el navegador cada prenda numerada que apartó (su id real). El pedido la reserva
en el servidor por 30 minutos y el pago de prueba la marca como vendida.
