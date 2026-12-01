package com.jaguar.inventario;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

/**
 * Datos del formulario de alta de producto (Tarea 2.2). El código de barras no se captura: lo genera el sistema.
 * Todos los campos son obligatorios (CA-1.1).
 */
public record NuevoProducto(
        String codigo,
        String nombre,
        String tipo,
        String color,
        String talla,
        BigDecimal costoNeto,
        BigDecimal precioVenta,
        String proveedor,
        Integer almacenId,
        Integer existenciaInicial) {

    /** Límite de NUMERIC(12, 2). */
    private static final BigDecimal IMPORTE_MAXIMO = new BigDecimal("9999999999.99");

    /** Devuelve una copia limpia (sin espacios sobrantes, código en mayúsculas, importes a 2 decimales) o falla. */
    public NuevoProducto validado() {
        String codigoLimpio = texto("código", codigo, 40);
        if (!codigoLimpio.matches("[A-Za-z0-9][A-Za-z0-9._/-]*")) {
            throw new DatosInvalidosException(
                    "El código solo admite letras, números, punto, guion, guion bajo y diagonal, sin espacios.");
        }
        String nombreLimpio = texto("nombre", nombre, 120);
        String tipoLimpio = texto("tipo", tipo, 60);
        String colorLimpio = texto("color", color, 60);
        String tallaLimpia = texto("talla", talla, 20);
        BigDecimal costo = importe("costo neto", costoNeto);
        BigDecimal precio = importe("precio de venta", precioVenta);
        String proveedorLimpio = texto("proveedor", proveedor, 120);
        if (precio.compareTo(costo) <= 0) {
            throw new DatosInvalidosException("El precio de venta debe ser mayor al costo neto del producto."); // EX-1.2
        }
        if (almacenId == null || almacenId <= 0) {
            throw new DatosInvalidosException("Selecciona el almacén donde se registra la existencia inicial.");
        }
        if (existenciaInicial == null) {
            throw new DatosInvalidosException("La existencia inicial es obligatoria (puede ser 0).");
        }
        if (existenciaInicial < 0) {
            throw new DatosInvalidosException("La existencia inicial no puede ser negativa.");
        }
        if (existenciaInicial > ServicioInventario.CANTIDAD_MAXIMA) {
            throw new DatosInvalidosException("La existencia inicial no puede superar "
                    + ServicioInventario.CANTIDAD_MAXIMA + " unidades.");
        }
        return new NuevoProducto(codigoLimpio.toUpperCase(Locale.ROOT), nombreLimpio, tipoLimpio, colorLimpio,
                tallaLimpia, costo, precio, proveedorLimpio, almacenId, existenciaInicial);
    }

    private static String texto(String campo, String valor, int largoMaximo) {
        if (valor == null || valor.isBlank()) {
            throw new DatosInvalidosException("El campo " + campo + " es obligatorio.");
        }
        String limpio = valor.trim().replaceAll("\\s+", " ");
        if (limpio.length() > largoMaximo) {
            throw new DatosInvalidosException("El campo " + campo + " admite máximo " + largoMaximo + " caracteres.");
        }
        return limpio;
    }

    private static BigDecimal importe(String campo, BigDecimal valor) {
        if (valor == null) {
            throw new DatosInvalidosException("El " + campo + " es obligatorio.");
        }
        if (valor.signum() < 0) {
            throw new DatosInvalidosException("El " + campo + " no puede ser negativo.");
        }
        if (valor.stripTrailingZeros().scale() > 2) {
            throw new DatosInvalidosException("El " + campo + " admite máximo 2 decimales.");
        }
        if (valor.compareTo(IMPORTE_MAXIMO) > 0) {
            throw new DatosInvalidosException("El " + campo + " es demasiado grande.");
        }
        return valor.setScale(2, RoundingMode.UNNECESSARY);
    }
}
