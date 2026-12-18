# Parte 1 – Seguridad

## 1. Copiar los archivos
Descomprime este zip y copia su contenido sobre la raíz de tu repositorio `OriginCrow`
(acepta reemplazar los archivos).

## 2. Borrar estos 4 archivos (ya no se usan)
```powershell
git rm backend/api-gateway/src/main/java/com/origincrow/apigateway/config/CorsConfig.java
git rm backend/api-gateway/src/test/java/com/origincrow/apigateway/config/CorsConfigTest.java
git rm database/init.sql
git rm --cached frontend/cypress.env.json
Remove-Item frontend/cypress.env.json
```

> Alternativa: en lugar de los pasos 1 y 2, desde la raíz del repo ejecuta
> `git apply parte-1-seguridad.patch` (hace todo, incluidos los borrados).
> No copies `parte-1-seguridad.patch` ni este archivo al repositorio.

## 3. Crear tu .env
```powershell
Copy-Item .env.example .env
```
Cambia todas las claves. Para el secreto JWT:
```powershell
[Convert]::ToBase64String((1..48 | ForEach-Object { Get-Random -Maximum 256 }))
```

## 4. Recrear la base de datos local
Las claves de MySQL cambian y el script de inicio solo corre con un volumen nuevo.
Esto BORRA los datos de prueba locales:
```powershell
docker compose down -v
docker compose up --build
```

## 5. Verificar
```powershell
cd backend/api-gateway;  ./mvnw test; cd ../..
cd backend/auth-service; ./mvnw test; cd ../..
```
Luego Cypress: copia `frontend/cypress.env.example.json` como `frontend/cypress.env.json`
con el ADMIN_EMAIL y ADMIN_PASSWORD de tu `.env`, y ejecuta `npm run cy:run`.

## 6. Commit sugerido
```
git add -A
git commit -m "Implementar seguridad del API Gateway por roles (HU19) y gestión de empleados"
```
