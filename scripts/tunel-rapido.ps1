<#
  Origin Crow · Parte 6
  Publica la tienda con un túnel rápido de Cloudflare (sin cuenta ni dominio).

  Uso, desde la carpeta del proyecto:
    powershell -ExecutionPolicy Bypass -File scripts\tunel-rapido.ps1            # arrancar
    powershell -ExecutionPolicy Bypass -File scripts\tunel-rapido.ps1 -Detener   # apagar el túnel

  Qué hace:
    1. Levanta el proyecto con la tienda compilada (servicio "web") y el túnel.
    2. Lee en el registro del túnel la dirección https://...trycloudflare.com.
    3. La guarda en el .env como PUBLIC_BASE_URL, para que los QR abran esa dirección,
       y reinicia solo qr-service para que la tome.

  La dirección cambia cada vez que el túnel arranca. Para una fija hace falta el dominio (ver README).
#>
param([switch]$Detener)

$ErrorActionPreference = 'Stop'
$raiz = Split-Path -Parent $PSScriptRoot
Set-Location $raiz

if ($Detener) {
    docker compose --profile tunel-rapido stop tunel-rapido
    Write-Host 'Túnel apagado. La tienda sigue en tu PC en http://localhost:8000' -ForegroundColor Yellow
    return
}

$archivoEnv = Join-Path $raiz '.env'
if (-not (Test-Path $archivoEnv)) {
    throw 'No encuentro el archivo .env en la carpeta del proyecto. Cópialo de .env.example y llénalo primero.'
}

Write-Host 'Levantando el proyecto y la tienda compilada (la primera vez tarda unos minutos)...' -ForegroundColor Cyan
docker compose up -d --build web
if ($LASTEXITCODE -ne 0) { throw 'docker compose no pudo levantar el proyecto. Revisa que Docker Desktop esté abierto.' }

Write-Host 'Abriendo el túnel de Cloudflare...' -ForegroundColor Cyan
docker compose --profile tunel-rapido up -d --force-recreate tunel-rapido
if ($LASTEXITCODE -ne 0) { throw 'No se pudo arrancar el túnel.' }

# La dirección aparece en el registro del túnel a los pocos segundos
$url = $null
for ($i = 0; $i -lt 45 -and -not $url; $i++) {
    Start-Sleep -Seconds 2
    $registro = (docker compose --profile tunel-rapido logs --no-color tunel-rapido | Out-String)
    $encontradas = [regex]::Matches($registro, 'https://[a-z0-9-]+\.trycloudflare\.com') |
        ForEach-Object { $_.Value } | Where-Object { $_ -ne 'https://api.trycloudflare.com' }
    if ($encontradas) { $url = @($encontradas)[-1] }
}
if (-not $url) {
    throw 'El túnel no entregó una dirección en 90 segundos. Mira el detalle con: docker compose --profile tunel-rapido logs tunel-rapido'
}

# Guarda la dirección en el .env (sin tocar las demás líneas). Se escribe en UTF-8 sin BOM, como lo lee Docker.
function Escribir-VariableEnv([string[]]$lineas, [string]$nombre, [string]$valor) {
    $hecho = $false
    $nuevas = foreach ($l in $lineas) {
        if ($l -match "^\s*$nombre=") { "$nombre=$valor"; $hecho = $true } else { $l }
    }
    if (-not $hecho) { $nuevas = @($nuevas) + "$nombre=$valor" }
    return ,$nuevas
}
$lineas = [System.IO.File]::ReadAllLines($archivoEnv)
$lineas = Escribir-VariableEnv $lineas 'PUBLIC_BASE_URL' $url
$lineas = Escribir-VariableEnv $lineas 'QR_VERIFY_PATH' '/verificar/{token}'
[System.IO.File]::WriteAllLines($archivoEnv, $lineas, (New-Object System.Text.UTF8Encoding($false)))

Write-Host 'Actualizando los QR y los enlaces de los correos con la nueva dirección...' -ForegroundColor Cyan
docker compose up -d qr-service auth-service | Out-Null

Write-Host ''
Write-Host "Tienda:  $url" -ForegroundColor Green
Write-Host "Panel:   $url/admin" -ForegroundColor Green
Write-Host ''
Write-Host 'Comparte la dirección solo con quien quieras que la vea. Cambia cada vez que arranques el túnel.'
if ((Select-String -Path $archivoEnv -Pattern '^\s*ORDER_SANDBOX_PAYMENTS=false' -Quiet) -ne $true) {
    Write-Host 'Ojo: los pagos de prueba están encendidos. Si compartes el enlace con gente de afuera,' -ForegroundColor Yellow
    Write-Host 'pon ORDER_SANDBOX_PAYMENTS=false en el .env y corre: docker compose up -d sales-service' -ForegroundColor Yellow
}
# Cloudflare tarda un poco en publicar el nombre. Si el navegador lo busca antes, los DNS recuerdan
# "no existe" por varios minutos. Por eso se espera a que el nombre exista antes de abrir la tienda.
$nombre = ([uri]$url).Host
Write-Host 'Esperando a que la dirección esté lista en internet (hasta 3 minutos)...' -ForegroundColor Cyan
Start-Sleep -Seconds 20
$lista = $false
for ($i = 0; $i -lt 16 -and -not $lista; $i++) {
    foreach ($dns in '1.1.1.1', '8.8.8.8') {
        if ($lista) { break }
        try { Resolve-DnsName -Name $nombre -Server $dns -DnsOnly -ErrorAction Stop | Out-Null; $lista = $true } catch { }
    }
    if (-not $lista) { Start-Sleep -Seconds 10 }
}
if ($lista) {
    Write-Host 'Lista.' -ForegroundColor Green
    try { Start-Process $url } catch { }
} else {
    Write-Host "La dirección aún no responde. Espera unos minutos y ábrela a mano: $url" -ForegroundColor Yellow
    Write-Host 'Si tienes una VPN encendida (también la del navegador), apágala mientras pruebas.' -ForegroundColor Yellow
}
