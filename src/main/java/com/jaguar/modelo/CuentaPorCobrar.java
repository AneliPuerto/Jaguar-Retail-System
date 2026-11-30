package com.jaguar.modelo;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/** Modelo de dominio para la tabla {@code cuentas_por_cobrar} (ventas pagadas con Interuady). */
public record CuentaPorCobrar(
        long id,
        long ventaId,
        String dependencia,
        String cpResponsable,
        String solicitante,
        BigDecimal monto,
        Estado estado,
        Instant fechaLiquidacion) {

    public enum Estado {
        PENDIENTE("Pendiente"),
        LIQUIDADA("Liquidada");

        private final String valorBD;

        Estado(String valorBD) {
            this.valorBD = valorBD;
        }

        public String valorBD() {
            return valorBD;
        }

        public static Estado desdeBD(String valor) {
            for (Estado e : values()) {
                if (e.valorBD.equalsIgnoreCase(valor)) {
                    return e;
                }
            }
            throw new IllegalArgumentException("Estado de cuenta por cobrar desconocido: " + valor);
        }
    }

    public CuentaPorCobrar {
        if (ventaId <= 0) {
            throw new IllegalArgumentException("La cuenta por cobrar requiere un folio de venta válido.");
        }
        dependencia = requerirTexto("Departamento/Dependencia", dependencia);
        cpResponsable = requerirTexto("CP responsable del pago", cpResponsable);
        solicitante = requerirTexto("Solicitante/Autoriza", solicitante);
        Objects.requireNonNull(monto, "El monto es obligatorio.");
        if (monto.signum() < 0) {
            throw new IllegalArgumentException("El monto no puede ser negativo.");
        }
        Objects.requireNonNull(estado, "El estado es obligatorio.");

        // Coherencia con schema.sql: Liquidada siempre lleva fecha; Pendiente nunca.
        if (estado == Estado.PENDIENTE && fechaLiquidacion != null) {
            throw new IllegalArgumentException("Una cuenta Pendiente no debe tener fecha de liquidación.");
        }
        if (estado == Estado.LIQUIDADA && fechaLiquidacion == null) {
            throw new IllegalArgumentException("Una cuenta Liquidada requiere fecha de liquidación.");
        }
    }

    private static String requerirTexto(String campo, String valor) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(campo + " es obligatorio.");
        }
        return valor.trim();
    }
}
