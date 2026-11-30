package com.jaguar.pos.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class TicketTotalesTest {

    @Test
    void elIvaSeDesglosaDelPrecioConIvaYSumaElTotal() {
        List<DetalleVenta> detalles = List.of(
                new DetalleVenta(1, "7501000000011", "Playera Jaguar", 2, new BigDecimal("150.00")),
                new DetalleVenta(5, "7501000000059", "Gorra bordada UADY", 1, new BigDecimal("110.00")));
        ResumenVenta totales = ResumenVenta.desdeDetalles(detalles);

        assertEquals(new BigDecimal("410.00"), totales.total());
        assertEquals(new BigDecimal("353.45"), totales.subtotal());
        assertEquals(new BigDecimal("56.55"), totales.iva());
        assertEquals(totales.total(), totales.subtotal().add(totales.iva()));

        var ticket = new TicketVenta(7, LocalDate.of(2026, 11, 29), "CDU", 1, "Ventas CDU",
                MetodoPago.INTERUADY, detalles, totales);
        assertEquals(2, ticket.detalles().size());
    }

    @Test
    void metodoDePagoSeLeeDeLaBase() {
        assertEquals(MetodoPago.INTERUADY, MetodoPago.desdeBD("Interuady"));
        assertEquals(MetodoPago.EFECTIVO, MetodoPago.desdeBD("Efectivo"));
    }
}
