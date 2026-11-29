package com.camiones.model;

import java.time.LocalDate;

/**
 * Un viaje (vuelta) de un camión.
 * Utilidad bruta = factura − (diésel + casetas + chofer + gastos muertos).
 */
public record Viaje(
        Long id,
        LocalDate fecha,
        long camionId,
        Long choferId,
        String origen,
        String destino,
        double toneladas,
        double distanciaKm,
        double litros,
        double precioLitro,
        double casetas,
        double pagoChofer,
        double gastosMuertos,
        String notaGastos,
        String cartaPorte,
        double montoFactura,
        // Solo para mostrar (vienen del JOIN)
        String camionPlacas,
        String choferNombre) {

    public double costoDiesel() {
        return litros * precioLitro;
    }

    /** Kilómetros por litro; 0 si no hay litros capturados. */
    public double rendimiento() {
        return litros > 0 ? distanciaKm / litros : 0;
    }

    public double gastosTotales() {
        return costoDiesel() + casetas + pagoChofer + gastosMuertos;
    }

    public double utilidadBruta() {
        return montoFactura - gastosTotales();
    }

    public String ruta() {
        String o = origen == null ? "" : origen.trim();
        String d = destino == null ? "" : destino.trim();
        if (o.isEmpty() && d.isEmpty()) return "";
        return o + " → " + d;
    }
}
