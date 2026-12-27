# Origin Crow

Plataforma de producción, venta, inventario y trazabilidad de prendas mediante QR único.

- **Frontend:** React + Vite (`frontend/`)
- **Backend:** microservicios Spring Boot detrás de un API Gateway (`backend/`)
- **Base de datos:** MySQL, una base por microservicio
- **Contenedores:** Docker Compose

## Levantar el proyecto en local

1. Copia el archivo de variables y cambia **todos** los valores:

   ```powershell
   Copy-Item .env.example .env
   ```

2. Levanta todo:

   ```powershell
   docker compose up --build
   ```

3. El backend queda disponible solo en `http://localhost:8080` (API Gateway).
   Los microservicios y MySQL no se exponen a la red.

4. Al primer arranque se crean los roles y el administrador definido en
   `ADMIN_EMAIL` / `ADMIN_PASSWORD`.

## Seguridad (HU19)

Todas las peticiones pasan por el API Gateway, que valida el token con `auth-service`
y aplica los permisos por rol definidos en
`backend/api-gateway/src/main/java/com/origincrow/apigateway/security/AccessPolicy.java`.

| Rol | Acceso principal |
|---|---|
| Visitante | Catálogo, ficha pública del QR, registro e inicio de sesión |
| `CLIENTE` | Lo anterior + sus propias compras y su perfil |
| `PRODUCCION` | Prendas, QR, lotes y checklist de producción |
| `CALIDAD` | Consulta de prendas y producción, revisiones de control de calidad |
| `TIENDA_FISICA` | Inventario, movimientos y ventas físicas |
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

## Pruebas

- Backend: `.\mvnw.cmd test` dentro de cada servicio (Windows). Usan H2 en memoria, no necesitan Docker.
- Cypress: copia `frontend/cypress.env.example.json` como `frontend/cypress.env.json`
  con las credenciales del administrador del `.env` y ejecuta `npm run cy:run`.
