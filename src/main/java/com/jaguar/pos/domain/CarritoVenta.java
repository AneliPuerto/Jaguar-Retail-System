package com.jaguar.pos.domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Carrito de una venta presencial, aislado por sesión de usuario. */
public class CarritoVenta {
    private final Map<Long, Linea> lineas = new LinkedHashMap<>();

    public void agregarProducto(ProductoPOS producto) {
        agregarProducto(producto, 1);
    }

    public void agregarProducto(ProductoPOS producto, int cantidad) {
        if (producto == null) throw new IllegalArgumentException("Selecciona un producto.");
        if (cantidad <= 0) throw new IllegalArgumentException("La cantidad debe ser mayor que cero.");

        Linea existente = lineas.get(producto.id());
        int nuevaCantidad = cantidad + (existente == null ? 0 : existente.detalle().cantidad());
        if (nuevaCantidad > producto.existenciaDisponible()) {
            throw new IllegalStateException("La cantidad supera las existencias de esta bodega.");
        }

        DetalleVenta detalle = new DetalleVenta(
                producto.id(), producto.codigoBarras(), producto.nombre(), nuevaCantidad,
                existente == null ? producto.precioUnitarioConIva() : existente.detalle().precioUnitarioConIva());
        lineas.put(producto.id(), new Linea(detalle, producto.existenciaDisponible()));
    }

    public void cambiarCantidad(long productoId, int cantidad) {
        Linea linea = buscarLinea(productoId);
        if (cantidad <= 0) throw new IllegalArgumentException("La cantidad debe ser mayor que cero.");
        if (cantidad > linea.existenciaDisponible()) {
            throw new IllegalStateException("La cantidad supera las existencias de esta bodega.");
        }
        DetalleVenta anterior = linea.detalle();
        lineas.put(productoId, new Linea(new DetalleVenta(anterior.productoId(), anterior.codigoBarras(),
                anterior.nombreProducto(), cantidad, anterior.precioUnitarioConIva()), linea.existenciaDisponible()));
    }

    public void quitarProducto(long productoId) {
        if (lineas.remove(productoId) == null) {
            throw new IllegalArgumentException("El producto no está en el carrito.");
        }
    }

    public List<DetalleVenta> obtenerDetalles() {
        return lineas.values().stream().map(Linea::detalle).toList();
    }

    public ResumenVenta calcularTotales() {
        return ResumenVenta.desdeDetalles(obtenerDetalles());
    }

    public boolean estaVacio() {
        return lineas.isEmpty();
    }

    public void limpiar() {
        lineas.clear();
    }

    private Linea buscarLinea(long productoId) {
        Linea linea = lineas.get(productoId);
        if (linea == null) throw new IllegalArgumentException("El producto no está en el carrito.");
        return linea;
    }

    private record Linea(DetalleVenta detalle, int existenciaDisponible) { }
}

