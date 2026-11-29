package com.jaguar.pos.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Fotografía del producto y precio cobrado en el momento de la venta. */
public record DetalleVenta(
        long productoId,
        String codigoBarras,
        String nombreProducto,
        int cantidad,
        BigDecimal precioUnitarioConIva) {

    public DetalleVenta {
        if (productoId <= 0) throw new IllegalArgumentException("El detalle requiere un producto válido.");
        if (codigoBarras == null || codigoBarras.isBlank()) {
            throw new IllegalArgumentException("El detalle requiere código de barras.");
        }
        if (nombreProducto == null || nombreProducto.isBlank()) {
            throw new IllegalArgumentException("El detalle requiere nombre de producto.");
        }
        if (cantidad <= 0) throw new IllegalArgumentException("La cantidad debe ser mayor que cero.");
        if (precioUnitarioConIva == null || precioUnitarioConIva.signum() < 0) {
            throw new IllegalArgumentException("El precio debe ser cero o mayor.");
        }
        precioUnitarioConIva = precioUnitarioConIva.setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal importeConIva() {
        return precioUnitarioConIva.multiply(BigDecimal.valueOf(cantidad)).setScale(2, RoundingMode.HALF_UP);
    }
}

