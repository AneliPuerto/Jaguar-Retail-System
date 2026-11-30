package com.jaguar.pos.domain;

public enum MetodoPago {
    EFECTIVO("Efectivo"),
    TARJETA("Tarjeta"),
    INTERUADY("Interuady");

    private final String valorBD;

    MetodoPago(String valorBD) {
        this.valorBD = valorBD;
    }

    /** Inverso de {@link #valorBD()}: convierte el texto guardado en la base. */
    public static MetodoPago desdeBD(String valor) {
        for (MetodoPago metodo : values()) {
            if (metodo.valorBD.equals(valor)) return metodo;
        }
        throw new IllegalArgumentException("Método de pago desconocido: " + valor);
    }

    /** Texto exacto aceptado por la restricción CHECK de ventas.metodo_pago. */
    public String valorBD() {
        return valorBD;
    }
}

