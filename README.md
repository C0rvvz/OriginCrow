# Origin Crow

Plataforma de producción, venta, inventario y trazabilidad de prendas mediante QR único.

- **Frontend:** React + Vite (`frontend/`)
- **Backend:** microservicios Spring Boot detrás de un API Gateway (`backend/`)
- **Base de datos:** MySQL, una base por microservicio
- **Configuración centralizada:** Spring Cloud Config (`backend/config-service`)
- **Contenedores:** Docker Compose y Kubernetes (`k8s/`), despliegue con Ansible (`ansible/`)
- **Integración continua:** Jenkins (`Jenkinsfile`) con SonarQube (`sonar-project.properties`)

Documentos:

| Tema | Archivo |
|---|---|
| Publicar en Cloudflare (dominio, túnel, Zero Trust del panel, Turnstile, WAF, correo) | `docs/despliegue/CLOUDFLARE.md` |
| Revisión de seguridad con MITRE ATT&CK | `docs/seguridad/MITRE-ATTACK.md` |
| Kubernetes | `k8s/LEEME.md` |
| Ansible | `ansible/LEEME.md` |

## Levantar el proyecto en local

1. Copia el archivo de variables y cambia **todos** los valores:

   ```powershell
   Copy-Item .env.example .env
   ```

2. Levanta todo:

   ```powershell
   docker compose up --build
   ```

3. Quedan dos puertas, solo desde tu PC (nunca desde la red):
   - `http://localhost:8000`: la tienda y el panel compilados (nginx), lo mismo que se publica con el túnel.
   - `http://localhost:8080`: el API Gateway (para Vite, Cypress y el cargador del catálogo).

   Los microservicios y MySQL no se exponen.

4. Al primer arranque se crean los roles y el administrador definido en
   `ADMIN_EMAIL` / `ADMIN_PASSWORD`.

5. Carga las 29 prendas reales (una sola vez; si lo corres de nuevo, solo completa lo que falte):

   ```powershell
   node scripts/cargar-catalogo.mjs
   ```

6. Levanta la tienda:

   ```powershell
   cd frontend
   npm install
   npm run dev
   ```

   Abre `http://localhost:5173`. Vite reenvía `/api` al gateway (`VITE_API_PROXY`, por defecto
   `http://localhost:8080`), así que el navegador no necesita CORS.

## Seguridad (HU19)

Todas las peticiones pasan por el API Gateway, que valida el token con `auth-service`
y aplica los permisos por rol definidos en
`backend/api-gateway/src/main/java/com/origincrow/apigateway/security/AccessPolicy.java`.

| Rol | Acceso principal |
|---|---|
| Visitante | Catálogo, ficha pública del QR, registro e inicio de sesión |
| `CLIENTE` | Lo anterior + comprar en la tienda online, sus pedidos, compras y perfil |
| `PRODUCCION` | Prendas, QR, lotes y checklist de producción |
| `CALIDAD` | Consulta de prendas y producción, revisiones de control de calidad |
| `TIENDA_FISICA` | Inventario, movimientos, ventas físicas y envío de pedidos online |
| `ADMINISTRADOR` | Todo, incluidos usuarios, roles y reportes |

Los empleados se crean desde `POST /api/auth/users` (solo administrador).
Las rutas que no aparecen en la tabla de permisos se rechazan por defecto.

## Ciclo de vida de una prenda

```
CREADA ──(finalizar producción)──▶ EN_PRODUCCION ──▶ EN_CALIDAD ──(revisión)──▶ APROBADA
                                         ▲                               └──▶ RECHAZADA ─┐
                                         └──────────────(corregir y finalizar de nuevo)──┘
```

| Paso | Endpoint | Regla |
|---|---|---|
| Checklist | `POST /api/production-steps` | Los pasos son obligatorios salvo `"obligatorio": false` |
| Finalizar producción (HU14) | `POST /api/production-steps/garment-unit/{id}/finish` | Falla si queda algún paso obligatorio pendiente |
| Control de calidad (HU15) | `POST /api/quality-reviews` | Solo prendas `EN_CALIDAD`; si un punto falla se rechaza y la observación es obligatoria |
| Movimiento de inventario (HU16) | `POST /api/inventory-movements` | El origen debe ser la ubicación real; `DISPONIBLE` solo para prendas `APROBADA` |
| Venta física (HU17) | `POST /api/sales` | La prenda debe estar `DISPONIBLE` en `TIENDA_FISICA`; se marca `VENDIDA` de forma atómica (no se puede vender dos veces) |

El cambio manual de estado (`PATCH /api/garment-units/{id}/status`) queda solo para el administrador
y también respeta estas transiciones.

## Tienda online en modo sandbox (Parte 3)

```
              crear pedido (reserva atómica)          pagar APROBADO
DISPONIBLE ─────────────────────────────▶ RESERVADA ─────────────────▶ VENDIDA ──(entregado)──▶ ENTREGADA
     ▲                                        │
     └──── pago RECHAZADO, cancelación o 30 minutos sin pagar ┘
```

| Paso | Endpoint | Quién | Regla |
|---|---|---|---|
| Crear pedido | `POST /api/orders` | `CLIENTE` | Hasta 5 prendas, cada una `DISPONIBLE` en `BODEGA` o `VENTA_ONLINE`. El precio sale del catálogo. Máximo 3 pedidos sin pagar por cliente |
| Mis pedidos | `GET /api/orders/my` | `CLIENTE` | Solo los propios |
| Ver un pedido | `GET /api/orders/{id}` | dueño o personal | A otro cliente le responde 404 |
| Pagar (sandbox) | `POST /api/orders/{id}/pay` | dueño | `{"metodoPago":"TARJETA\|PSE\|NEQUI\|DAVIPLATA","simularResultado":"APROBADO\|RECHAZADO"}`. Aprobado: prendas `VENDIDA` y una venta `ONLINE` por prenda. Rechazado: pedido cancelado y prendas liberadas |
| Cancelar | `POST /api/orders/{id}/cancel` | dueño o personal | Solo pedidos `PENDIENTE_PAGO` |
| Envío | `PATCH /api/orders/{id}/status` | `ADMINISTRADOR`, `TIENDA_FISICA` | `PAGADO → ENVIADO` (con `numeroGuia`) `→ ENTREGADO` (la prenda queda `ENTREGADA` en `CLIENTE`) |
| Todos los pedidos | `GET /api/orders?estado=` | `ADMINISTRADOR`, `TIENDA_FISICA` | Filtro opcional por estado |

- La reserva dura `ORDER_RESERVATION_MINUTES` (30 por defecto). Cada minuto, `sales-service` cancela los
  pedidos vencidos y libera sus prendas.
- Si `garment-service` no responde al confirmar o liberar una prenda, el pedido la marca como pendiente
  y la tarea programada lo reintenta. Un pedido no se puede enviar mientras tenga prendas sin confirmar.
- Una prenda `RESERVADA` no se puede mover de inventario ni cambiar a mano.
- **Sandbox:** no se cobra ni se envían datos de tarjeta. Para producción se reemplaza `simularResultado`
  por la confirmación de una pasarela real.

### Historial de escaneos del QR

Cada consulta a la ficha pública queda en `qr_scan_logs` con su resultado (`AUTENTICA`, `INACTIVO`
o `NO_ENCONTRADO`). Un escaneo anónimo no guarda datos de quien escanea; si el cliente verifica con
la sesión iniciada (`/api/my-garments/verify/{token}`), se guarda su id para su historial. El personal lo consulta en `GET /api/qr-scans?resultado=`
o `GET /api/qr-tokens/{id}/scans`. Muchos `NO_ENCONTRADO` o un QR con escaneos anormales son señales de copia.

## Tienda online (Parte 4)

La tienda es la app React de `frontend/`. Rutas:

| Ruta | Qué hace |
|---|---|
| `/` y `/prenda/{slug}` | Tienda completa (drop, perchero, vitrina, looks, filtros, bolsa, chat) con precios y stock del API |
| `/cuenta` | Iniciar sesión, crear cuenta (contraseña mínimo 8), mis pedidos, mis prendas y escaneadas |
| `/pagar` | Datos de envío y creación del pedido (reserva de 30 minutos) |
| `/pedido/{id}` | Cuenta regresiva y pago de prueba (sandbox), cancelar, estado del envío |
| `/verificar/{código}` | Ficha de autenticidad del QR y botón para vincular la prenda al perfil |
| cualquier otra | 404 interactivo: los números se cayeron del perchero |

Si el API no responde, la tienda muestra el catálogo en **vista previa** (sin compras).

| Endpoint nuevo | Quién | Para qué |
|---|---|---|
| `GET /api/products/slug/{slug}` | público | Producto por su dirección en la tienda |
| `PATCH /api/products/{id}` | `ADMINISTRADOR` | Precio, descuento (`precioAnterior` / `quitarDescuento`), sello, fotos (`media`), destacado, orden, estado |
| `GET /api/public/stock` y `/product/{id}` | público | Prendas disponibles por talla (solo id y número de edición) |
| `POST /api/my-garments` `{"token"}` | `CLIENTE` | Vincular una prenda comprada (`VENDIDA`/`ENTREGADA`); una prenda tiene un solo dueño |
| `GET /api/my-garments` | `CLIENTE` | Mis prendas |
| `GET /api/my-garments/verify/{token}` | `CLIENTE` | Verificar con sesión: guarda el escaneo y dice si la prenda es suya |
| `GET /api/my-garments/scans` | `CLIENTE` | Mis prendas escaneadas |
| `GET /api/public/qr/{token}/owner` | público | Si la prenda ya tiene dueño (sin decir quién) |

- **Cupón y envío:** `POST /api/orders` acepta `cupon` (ej. `CROW10`, 10%). Debajo de $250.000 se cobra
  envío de $12.000. Se configuran en `sales-service` (`origin.orders.coupons.*`, `ORDER_SHIPPING_COST`,
  `ORDER_FREE_SHIPPING_FROM`). El pedido responde `subtotal`, `descuento`, `envio`, `total` y `segundosParaPagar`.
- **QR hacia la tienda:** para que el QR abra la ficha de la tienda en vez del JSON del API, en el `.env`
  pon `PUBLIC_BASE_URL=http://localhost:5173` y `QR_VERIFY_PATH=/verificar/{token}` (con el dominio, la URL pública).
  Solo afecta a los QR nuevos.
- **Catálogo:** `frontend/src/data/catalogo.js` tiene fotos, textos y tallas iniciales; el cargador
  `scripts/cargar-catalogo.mjs` lo usa para crear colecciones, productos y prendas por el flujo real
  (producción → calidad → QR → inventario). `--actualizar` vuelve a aplicar precio, descuento y fotos.

## Panel de administración (Parte 5)

Se entra por `/admin` con una cuenta del personal (un `CLIENTE` no pasa). El menú cambia según el rol:

| Sección | Quién la ve | Qué hace |
|---|---|---|
| Inicio | todo el personal | Lo pendiente según el rol (pedidos por enviar, diseños por aprobar, prendas por revisar) |
| Estudio de diseño (`/admin/estudio`) | Administrador, Producción | Estudio 3D: capas, arte, textos y plantillas; guarda en el servidor |
| Diseños | Administrador, Producción | Borrador → En revisión → Aprobado (solo el administrador aprueba) → Archivado; duplicar y crear producto |
| Productos | todo el personal (solo el administrador edita) | Precio, descuento, sello, fotos, orden, destacado y estado; colecciones |
| Producción y calidad | Administrador, Producción, Calidad | Lotes con avance por etapa: iniciar, enviar a calidad, aprobar o rechazar con motivo, reprocesar, generar QR, poner a la venta y etiquetas QR para imprimir |
| Pedidos | Administrador, Tienda física | Despachar con número de guía, marcar entregado o cancelar |
| Inventario | todo el personal | Cada prenda única, su historial y moverla entre bodega, tienda online y tienda física |
| Usuarios | Administrador | Crear empleados, cambiar rol, activar o desactivar |
| Reportes | Administrador | Ventas, prendas por estado, ventas por canal y mejores clientes |

**Imágenes del estudio:** se guardan en la carpeta `archivos/` de la raíz (en Docker es el volumen
`./archivos:/data/archivos` del `catalog-service`; fuera de Docker, `APP_FILES_DIR`). Solo PNG, JPG o WEBP
de hasta 8 MB; los SVG se convierten a PNG en el navegador antes de subirlos. La carpeta no se sube a GitHub:
haz copia de seguridad de ella junto con la base de datos.

| Endpoint nuevo | Quién | Para qué |
|---|---|---|
| `GET /api/designs` y `/{id}` | personal | Ya no es público |
| `PUT /api/designs/{id}` | Administrador, Producción | Editar (un diseño aprobado vuelve a borrador; si ya tiene productos hay que duplicarlo) |
| `PATCH /api/designs/{id}/estado` `{"estado"}` | Administrador, Producción | Cambiar de estado; solo el administrador aprueba; no se archiva con productos activos |
| `DELETE /api/designs/{id}` | Administrador, Producción | Borrar un diseño sin productos |
| `POST /api/files` (campo `archivo`) | Administrador, Producción | Subir una imagen; responde `{url}` |
| `GET /api/files/{nombre}` | público | Ver la imagen (para la tienda y el estudio) |

## Publicar en internet con Cloudflare Tunnel (Parte 6)

El túnel conecta tu PC con Cloudflare **sin abrir puertos en el router**. Solo publica el servicio `web`
(nginx): la tienda, el panel y `/api`. El gateway, los microservicios y MySQL siguen cerrados.

```
visitante ──https──> Cloudflare ──túnel──> cloudflared ──> web (nginx) ──/api──> api-gateway ──> servicios
```

### Túnel rápido (sin cuenta ni dominio)

```powershell
powershell -ExecutionPolicy Bypass -File scripts\tunel-rapido.ps1            # arranca y abre la tienda
powershell -ExecutionPolicy Bypass -File scripts\tunel-rapido.ps1 -Detener   # apaga el túnel
```

El script levanta todo, lee la dirección `https://...trycloudflare.com`, la guarda en el `.env` como
`PUBLIC_BASE_URL` y reinicia `qr-service` para que los QR la usen. La dirección **cambia cada vez**
que arranca el túnel: sirve para mostrar la tienda, no para imprimir etiquetas.

### Túnel con tu dominio (cuando lo compres)

1. Agrega el dominio a Cloudflare (plan gratis) y cambia los DNS donde lo compraste por los que te da Cloudflare.
2. En el panel de Cloudflare entra a **Networking > Tunnels > Create Tunnel** y ponle un nombre (ej. `origin-crow`).
   Para ver el token: abre el túnel y elige **Add a replica**; copia solo el texto largo que va después de `--token`.
3. En el túnel, en **Routes > Add route > Published application**, elige `tienda` y tu dominio como hostname,
   y como servicio `http://web:80`.
4. En el `.env`:

   ```
   TUNNEL_TOKEN=el-token-que-copiaste
   PUBLIC_BASE_URL=https://tienda.tudominio.com
   ORDER_SANDBOX_PAYMENTS=false
   ```

5. Arranca: `docker compose --profile tunel up -d` (y `docker compose up -d qr-service sales-service` para que tomen el `.env`).

### Qué se cuida al publicar

| Qué | Cómo |
|---|---|
| Puertos | Gateway, web y MySQL solo en `127.0.0.1`; el túnel sale desde tu PC hacia Cloudflare |
| Contraseñas | Login y registro: 6 intentos seguidos por visitante y luego uno cada 6 segundos (si no, 429) |
| Pedidos | 4 pedidos nuevos seguidos por visitante y luego uno cada 10 segundos, además del límite de 3 pedidos sin pagar por cliente |
| Pagos de prueba | `ORDER_SANDBOX_PAYMENTS=false` impide "pagar" sin pasarela real; los pedidos quedan apartados y se ven en el panel |
| Cabeceras | `nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy`, `Permissions-Policy`; Cloudflare pone el HTTPS |
| Rutas internas | `/actuator` y archivos ocultos devuelven 404 |
| QR | Se arman con la `PUBLIC_BASE_URL` actual: si cambia el túnel o llega el dominio, se actualizan solos (los ya impresos no) |
| Mismo origen | El gateway usa el dominio y el `https` que vio el visitante (`forward-headers-strategy: native`), sin agregarlo a `CORS_ALLOWED_ORIGINS` |

**Para que la tienda siga en línea:** Docker Desktop debe abrir al iniciar Windows, y el PC no debe
suspenderse (Configuración > Sistema > Inicio/apagado y suspensión > Nunca). Todos los servicios tienen
`restart: unless-stopped`, así que vuelven solos después de reiniciar.

## Pruebas

- Backend: `.\mvnw.cmd test` dentro de cada servicio (Windows). Usan H2 en memoria, no necesitan Docker.
- Cypress: copia `frontend/cypress.env.example.json` como `frontend/cypress.env.json`
  con las credenciales del administrador del `.env` y ejecuta `npm run cy:run`.
  Las credenciales se leen con `cy.env()` (`allowCypressEnv: false`); la URL del API está en `expose.apiUrl`.
  Las pruebas `*-ui.cy.js` simulan el API y solo necesitan `npm run dev`.
- Frontend: `npm test` (Vitest, pruebas unitarias de `src/lib`) y `npm run lint` (oxlint).
- Dependencias: `npm audit` en `frontend/` (0 vulnerabilidades).
- Todo junto y SonarQube: `powershell -ExecutionPolicy Bypass -File scripts\calidad.ps1`.
- Jenkins corre lo mismo en cada cambio (`Jenkinsfile`): secretos fuera del repo, pruebas con cobertura,
  lint, auditoría, SonarQube con *quality gate* e imágenes Docker.

## Perfil del cliente

En **Mi cuenta** cada cliente tiene, además de sus pedidos, prendas y escaneos:

| Pestaña | Qué hace |
|---|---|
| Mis datos | Nombre, celular, fecha de nacimiento, documento (opcional, para la factura), tallas y autorización para novedades por correo o WhatsApp (por defecto apagada) |
| Direcciones | Hasta 5, una por defecto; el pago se llena solo con ella |
| Seguridad | Cambiar contraseña, cerrar la sesión en los demás dispositivos y ver la actividad reciente (IP a medias) |
| Privacidad | Descargar todos sus datos en un archivo y eliminar la cuenta |

**Eliminar la cuenta** (derecho de supresión, Ley 1581 de 2012) pide la contraseña (o el correo si entró con
Google/Facebook) y escribir `ELIMINAR`. Borra nombre, correo, celular, documento, tallas y direcciones; cierra
todas las sesiones; cancela los pedidos sin pagar (las prendas vuelven a la tienda) y quita los datos de contacto
de los pedidos, que se conservan solo con valores y prendas como soporte contable. No se puede eliminar con un
pedido pagado que aún no llega. Las rutas están en `/api/auth/perfil/**` (auth-service) y la ruta interna
`/internal/clientes/{id}/anonimizar` de sales-service no pasa por el gateway ni por nginx.
