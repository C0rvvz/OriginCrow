# Parte 2 – Reglas de negocio

Descomprime este zip FUERA del repositorio (por ejemplo en Descargas).

## 1. Aplicar el cambio (desde la raíz del repo)
```powershell
git apply "$HOME\Downloads\OriginCrow-Parte2-Reglas\parte-2-reglas.patch"
git status
```

## 2. Pruebas unitarias (ya no necesitan Docker: usan H2 en memoria)
Ejecuta en cada servicio modificado:
```powershell
foreach ($s in "api-gateway","auth-service","catalog-service","garment-service","inventory-service","production-service","qr-service","report-service","sales-service") {
  Write-Host "===== $s" -ForegroundColor Cyan
  Push-Location "backend\$s"; .\mvnw.cmd -q test; Pop-Location
}
```
La primera vez descarga H2, puede tardar un poco.

## 3. Reconstruir y levantar
Se agregan tablas y columnas nuevas (quality_reviews, obligatorio, vendedor_id);
Hibernate las crea solo, NO hace falta borrar la base de datos.
```powershell
docker compose up --build -d
```

## 4. Pruebas E2E con Cypress (con todo levantado)
```powershell
cd frontend
npx cypress run
```

## 5. Commit sugerido
```powershell
git add -A
git commit -m "Implementar reglas de negocio: calidad, checklist, inventario y venta atómica (HU14-HU17)"
git push
```
