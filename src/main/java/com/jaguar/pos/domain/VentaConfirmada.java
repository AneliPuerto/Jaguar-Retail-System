package com.jaguar.pos.domain;

import java.time.LocalDate;
import java.util.List;

/** Respuesta para mostrar e imprimir el comprobante de una venta guardada. */
public record VentaConfirmada(
        long id,
        LocalDate fecha,
        String nombreUsuario,
        long bodegaId,
        MetodoPago metodoPago,
        List<DetalleVenta> detalles,
        ResumenVenta totales) {

    public VentaConfirmada {
        detalles = List.copyOf(detalles);
    }
}

