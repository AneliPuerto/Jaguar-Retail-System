package com.jaguar.pos.domain;

import java.math.BigDecimal;

/** Datos del catálogo y existencias necesarios para vender en una bodega. */
public record ProductoPOS(
        long id,
        String codigoBarras,
        String nombre,
        BigDecimal precioUnitarioConIva,
        int existenciaDisponible,
        String imagenUrl) {

    public ProductoPOS {
        if (id <= 0) throw new IllegalArgumentException("El producto requiere un id válido.");
        if (codigoBarras == null || codigoBarras.isBlank()) {
            throw new IllegalArgumentException("El producto requiere código de barras.");
        }
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El producto requiere nombre.");
        }
        if (precioUnitarioConIva == null || precioUnitarioConIva.signum() < 0) {
            throw new IllegalArgumentException("El precio debe ser cero o mayor.");
        }
        if (existenciaDisponible < 0) {
            throw new IllegalArgumentException("La existencia no puede ser negativa.");
        }
    }
}

