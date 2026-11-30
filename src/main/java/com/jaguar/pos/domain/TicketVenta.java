package com.jaguar.pos.domain;

import java.time.LocalDate;
import java.util.List;

/** Todo lo que imprime el ticket de una venta ya guardada. Los totales los recalcula el servidor. */
public record TicketVenta(
        long folio,
        LocalDate fecha,
        String sucursal,
        long bodegaId,
        String vendedor,
        MetodoPago metodoPago,
        List<DetalleVenta> detalles,
        ResumenVenta totales) {

    public TicketVenta {
        detalles = List.copyOf(detalles);
    }
}
