# Genera la app lista para entregar al cliente, con Java incluido (el cliente no instala nada aparte).
#
#   .\empaquetar.ps1                 -> compila y genera ambos (el instalador solo si hay WiX)
#   .\empaquetar.ps1 -SinCompilar    -> usa el target\control-flota.jar ya existente
#
# Resultado en target\dist\:
#   - "Control de Flota\"                  versión portátil: carpeta con "Control de Flota.exe"
#   - "Control de Flota-portatil.zip"      la misma carpeta comprimida, para enviar
#   - "Control de Flota-1.0.0.exe"         instalador (requiere WiX Toolset 3.x en el PATH)
#
# WiX 3.x: https://github.com/wixtoolset/wix3/releases (wix314-binaries.zip). Basta con descomprimirlo y
# agregar la carpeta al PATH, o pasarla con -Wix "C:\ruta\a\wix".

param(
    [switch]$SinCompilar,
    [string]$Wix = "",
    [string]$Mvn = "mvn"
)

$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

$Nombre   = "Control de Flota"
$Version  = "1.0.0"
# Identificador fijo del producto: NO cambiarlo, así una versión nueva reemplaza a la anterior al instalarse.
$UpgradeUuid = "862d6ea5-4936-4bf8-ad8d-d594e1a146c3"
$Modulos  = "java.base,java.desktop,java.sql,java.logging,jdk.jfr,jdk.unsupported,jdk.localedata"
$Dist     = "target\dist"
$Entrada  = "target\jpackage-input"

if (-not $SinCompilar) {
    Write-Host "== Compilando..."
    & $Mvn -q package
    if ($LASTEXITCODE -ne 0) { throw "Falló la compilación." }
}
if (-not (Test-Path "target\control-flota.jar")) { throw "No existe target\control-flota.jar. Compile primero." }

# jpackage toma todo lo que hay en --input: solo copiamos el jar.
Remove-Item -Recurse -Force $Entrada, $Dist -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force $Entrada, $Dist | Out-Null
Copy-Item "target\control-flota.jar" $Entrada

Write-Host "== Generando versión portátil (con Java incluido)..."
jpackage --type app-image `
    --name $Nombre --app-version $Version `
    --description "Control de viajes, diésel, utilidad y mantenimiento de camiones" `
    --input $Entrada --main-jar control-flota.jar --main-class com.camiones.Launcher `
    --icon packaging\icono.ico `
    --add-modules $Modulos `
    --jlink-options "--strip-debug --no-header-files --no-man-pages --strip-native-commands" `
    --java-options "-Dfile.encoding=UTF-8" `
    --dest $Dist
if ($LASTEXITCODE -ne 0) { throw "Falló jpackage (app-image)." }

Compress-Archive -Path "$Dist\$Nombre" -DestinationPath "$Dist\$Nombre-portatil.zip" -Force
Write-Host "   Listo: $Dist\$Nombre\$Nombre.exe"

# ---- Instalador .exe (requiere WiX 3.x) ----
if ($Wix) { $env:PATH = "$Wix;$env:PATH" }
if (-not (Get-Command candle.exe -ErrorAction SilentlyContinue)) {
    Write-Warning "No se encontró WiX Toolset 3.x (candle.exe). Se omitió el instalador; la versión portátil sí se generó."
    exit 0
}

Write-Host "== Generando instalador..."
jpackage --type exe `
    --app-image "$Dist\$Nombre" `
    --name $Nombre --app-version $Version `
    --description "Control de viajes, diésel, utilidad y mantenimiento de camiones" `
    --icon packaging\icono.ico `
    --win-upgrade-uuid $UpgradeUuid `
    --win-per-user-install `
    --win-dir-chooser `
    --win-shortcut --win-menu --win-menu-group $Nombre `
    --dest $Dist
if ($LASTEXITCODE -ne 0) { throw "Falló jpackage (instalador)." }
Write-Host "   Listo: $Dist\$Nombre-$Version.exe"
