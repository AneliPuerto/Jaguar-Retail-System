package com.jaguar.pos.domain;

public enum MetodoPago {
    EFECTIVO("Efectivo"),
    TARJETA("Tarjeta"),
    INTERUADY("Interuady");

    private final String valorBD;

    MetodoPago(String valorBD) {
        this.valorBD = valorBD;
    }

    /** Texto exacto aceptado por la restricción CHECK de ventas.metodo_pago. */
    public String valorBD() {
        return valorBD;
    }
}

