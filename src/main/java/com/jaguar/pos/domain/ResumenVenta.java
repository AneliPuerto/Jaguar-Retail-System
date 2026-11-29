package com.jaguar.pos.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Totales contables derivados de precios de catálogo que ya incluyen IVA. */
public record ResumenVenta(BigDecimal subtotal, BigDecimal iva, BigDecimal total) {
    private static final BigDecimal FACTOR_CON_IVA = new BigDecimal("1.16");

    public static ResumenVenta desdeDetalles(List<DetalleVenta> detalles) {
        if (detalles == null || detalles.isEmpty()) {
            throw new IllegalArgumentException("No se puede calcular una venta sin productos.");
        }

        BigDecimal total = detalles.stream()
                .map(DetalleVenta::importeConIva)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal subtotal = total.divide(FACTOR_CON_IVA, 2, RoundingMode.HALF_UP);
        BigDecimal iva = total.subtract(subtotal).setScale(2, RoundingMode.HALF_UP);
        return new ResumenVenta(subtotal, iva, total);
    }
}

