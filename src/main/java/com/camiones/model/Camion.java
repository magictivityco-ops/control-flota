package com.camiones.model;

import java.time.LocalDate;

public record Camion(
        Long id,
        String placas,
        String marca,
        String modelo,
        Integer anio,
        String color,
        double kmActual,
        double intervaloServicio,
        double kmUltimoServicio,
        LocalDate venceSeguro,
        LocalDate venceVerificacion) {

    /** Elemento ficticio para filtros "Todos". */
    public static final Camion TODOS = new Camion(null, "Todos los camiones", null, null, null, null, 0, 0, 0, null, null);

    public String descripcion() {
        StringBuilder sb = new StringBuilder();
        for (String s : new String[]{marca, modelo, anio == null ? null : anio.toString(), color}) {
            if (s != null && !s.isBlank()) {
                if (!sb.isEmpty()) sb.append(' ');
                sb.append(s.trim());
            }
        }
        return sb.toString();
    }

    public double kmProximoServicio() {
        return kmUltimoServicio + intervaloServicio;
    }

    public double kmRestantesServicio() {
        return kmProximoServicio() - kmActual;
    }

    public Camion conKm(double km) {
        return new Camion(id, placas, marca, modelo, anio, color, km, intervaloServicio, kmUltimoServicio, venceSeguro, venceVerificacion);
    }

    @Override
    public String toString() {
        if (id == null) return placas;
        String d = descripcion();
        return d.isEmpty() ? placas : placas + " — " + d;
    }
}
