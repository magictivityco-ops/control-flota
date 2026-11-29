package com.camiones.model;

import java.time.LocalDate;

public record Servicio(Long id, long camionId, LocalDate fecha, double km, String descripcion, double costo,
                       String camionPlacas) {
}
