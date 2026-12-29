<#
  Origin Crow · Calidad (SonarQube local, RNF13)
  Corre las pruebas con cobertura y manda el análisis a SonarQube en tu PC.

  Uso, desde la carpeta del proyecto (con Docker Desktop abierto):
    powershell -ExecutionPolicy Bypass -File scripts\calidad.ps1                 # pruebas + análisis
    powershell -ExecutionPolicy Bypass -File scripts\calidad.ps1 -SoloPruebas    # sin SonarQube

  La primera vez:
    1. El script levanta SonarQube en http://localhost:9000 (usuario admin, contraseña admin: te pide cambiarla).
    2. En SonarQube: My Account > Security > Generate Tokens (tipo "Global Analysis Token").
    3. Vuelve a correr el script: te pide el token y no lo guarda en ningún archivo.
#>
param([switch]$SoloPruebas)

$ErrorActionPreference = 'Stop'
$raiz = Split-Path -Parent $PSScriptRoot
Set-Location $raiz

$servicios = 'auth-service','catalog-service','garment-service','qr-service','production-service',
             'inventory-service','sales-service','report-service','api-gateway','config-service'
$fallos = @()

Write-Host '== Backend: pruebas y cobertura (Maven en Docker) ==' -ForegroundColor Cyan
foreach ($s in $servicios) {
    Write-Host "-> $s"
    docker run --rm -v maven-repo:/root/.m2 -v "${raiz}\backend\${s}:/app" -w /app maven:3.9-eclipse-temurin-21 mvn -B -q verify -Pnube
    if ($LASTEXITCODE -ne 0) { $fallos += $s }
}

Write-Host '== Frontend: lint, pruebas y auditoría ==' -ForegroundColor Cyan
Push-Location frontend
npm ci --no-audit --no-fund
npm run lint
if ($LASTEXITCODE -ne 0) { $fallos += 'frontend-lint' }
npm run test:cobertura
if ($LASTEXITCODE -ne 0) { $fallos += 'frontend-pruebas' }
npm audit --omit=dev --audit-level=high
if ($LASTEXITCODE -ne 0) { $fallos += 'npm-audit' }
Pop-Location

if ($fallos.Count) { Write-Host ("Fallaron: " + ($fallos -join ', ')) -ForegroundColor Red } else { Write-Host 'Todas las pruebas pasaron.' -ForegroundColor Green }
if ($SoloPruebas) { return }

Write-Host '== SonarQube ==' -ForegroundColor Cyan
docker compose -f docker-compose.sonar.yml up -d
Write-Host 'Esperando a SonarQube (puede tardar 1-2 minutos la primera vez)...'
$listo = $false
for ($i = 0; $i -lt 60 -and -not $listo; $i++) {
    try { $estado = (Invoke-RestMethod http://localhost:9000/api/system/status -TimeoutSec 5).status; $listo = $estado -eq 'UP' } catch { }
    if (-not $listo) { Start-Sleep -Seconds 5 }
}
if (-not $listo) { throw 'SonarQube no arrancó. Mira: docker logs origin-crow-sonarqube' }

$seguro = Read-Host 'Pega tu token de SonarQube' -AsSecureString
$token = [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($seguro))
docker run --rm --network host -e SONAR_HOST_URL=http://localhost:9000 -e SONAR_TOKEN=$token -v "${raiz}:/usr/src" sonarsource/sonar-scanner-cli:11
$token = $null
Write-Host 'Listo. Abre http://localhost:9000/dashboard?id=origin-crow' -ForegroundColor Green
