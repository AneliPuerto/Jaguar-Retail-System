package com.jaguar.pos.domain;

import java.time.LocalDate;
import java.util.List;

/** Venta lista para persistirse después de validar carrito, sesión y pago. */
public record Venta(
        LocalDate fecha,
        long usuarioId,
        String nombreUsuario,
        long bodegaId,
        MetodoPago metodoPago,
        List<DetalleVenta> detalles,
        ResumenVenta totales,
        DatosInteruady datosInteruady) {

    public Venta {
        if (fecha == null) throw new IllegalArgumentException("La venta requiere fecha.");
        if (usuarioId <= 0 || bodegaId <= 0) throw new IllegalArgumentException("La venta requiere usuario y bodega válidos.");
        if (nombreUsuario == null || nombreUsuario.isBlank()) throw new IllegalArgumentException("La venta requiere vendedor.");
        if (metodoPago == null) throw new IllegalArgumentException("Selecciona el método de pago.");
        detalles = List.copyOf(detalles);
        totales = ResumenVenta.desdeDetalles(detalles);
        if (metodoPago == MetodoPago.INTERUADY && datosInteruady == null) {
            throw new IllegalArgumentException("Interuady requiere sus datos obligatorios.");
        }
        if (metodoPago != MetodoPago.INTERUADY && datosInteruady != null) {
            throw new IllegalArgumentException("Los datos Interuady solo aplican a ese método de pago.");
        }
    }

    public static Venta nueva(SesionPOS sesion, MetodoPago metodoPago,
                              List<DetalleVenta> detalles, DatosInteruady datosInteruady) {
        return new Venta(LocalDate.now(), sesion.usuarioId(), sesion.nombreUsuario(),
                sesion.bodegaId(), metodoPago, detalles, null, datosInteruady);
    }
}

