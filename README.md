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
