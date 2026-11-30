# Control de Flota

Aplicación de escritorio (JavaFX + SQLite) para llevar el control de camiones de carga: viajes, rendimiento de diésel, utilidad por viaje, cambios de aceite por kilometraje y vencimientos de documentos.

## Funciones

- **Viajes:** fecha, camión, chofer, ruta, toneladas, distancia, litros de diésel, casetas, pago al chofer, gastos muertos (federal, desponchadas…), número de carta porte y monto de la factura.
  - Calcula el **rendimiento (km/L)** y la **utilidad bruta** = factura − (diésel + casetas + chofer + gastos muertos).
  - Filtros por camión y rango de fechas, con totales.
- **Servicios:** tablilla de cambios de aceite por kilometraje (35,000 km por defecto, configurable por camión). Avisa cuando falta poco o ya se pasó, y guarda el historial de servicios.
- **Alertas:** tablero con todo lo vencido o por vencer: cambios de aceite, seguro y verificación de cada camión y licencia de cada chofer (aviso 30 días antes).
- **Camiones y Choferes:** catálogos con sus vigencias.

## Requisitos

- JDK 21
- Maven 3.9+

## Ejecutar

```bash
mvn javafx:run          # en desarrollo
mvn package             # genera target/control-flota.jar (incluye dependencias)
java -jar target/control-flota.jar
```

## Entregar al cliente (Java incluido)

```powershell
.\empaquetar.ps1          # compila y genera target\dist\
```

- `target\dist\Control de Flota\Control de Flota.exe`: versión portátil (también en `Control de Flota-portatil.zip`).
- `target\dist\Control de Flota-1.0.0.exe`: instalador con acceso directo en Escritorio y menú Inicio. Requiere
  [WiX Toolset 3.x](https://github.com/wixtoolset/wix3/releases) en el PATH (o `-Wix C:uta\wix`).
- **Firma digital:** el `.exe` no está firmado. En equipos con *Smart App Control* de Windows 11 activo se bloquea;
  en los demás, SmartScreen muestra "Windows protegió su PC" (Más información → Ejecutar de todas formas).
  Para evitarlo hay que firmarlo con un certificado de firma de código.

La base de datos se crea en `~/ControlFlota/flota.db`. Si está vacía, la primera vez se cargan **datos de ejemplo** para el demo; borre ese archivo para empezar en limpio.

## Estructura

```
src/main/java/com/camiones/
├── App.java / Launcher.java   # ventana principal y punto de entrada del JAR
├── model/                     # Camion, Chofer, Viaje, Servicio, Alerta
├── db/                        # SQLite: esquema, repositorios, datos de ejemplo
├── service/                   # cálculo de alertas y formatos (es-MX)
└── ui/                        # pantallas (una por pestaña) y utilerías
```
