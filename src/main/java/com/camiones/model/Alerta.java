package com.camiones.model;

public record Alerta(Nivel nivel, String tipo, String sujeto, String detalle, double orden) {

    public enum Nivel {
        VENCIDO("Vencido"), POR_VENCER("Por vencer");

        private final String etiqueta;

        Nivel(String etiqueta) {
            this.etiqueta = etiqueta;
        }

        @Override
        public String toString() {
            return etiqueta;
        }
    }
}
