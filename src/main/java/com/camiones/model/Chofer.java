package com.camiones.model;

import java.time.LocalDate;

public record Chofer(Long id, String nombre, String telefono, String licencia, LocalDate venceLicencia) {

    @Override
    public String toString() {
        return nombre;
    }
}
