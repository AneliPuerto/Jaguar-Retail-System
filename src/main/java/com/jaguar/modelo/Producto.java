package com.jaguar.modelo;

import java.math.BigDecimal;

/**
 * Artículo del catálogo (tabla {@code productos}).
 * {@code codigo} es el código interno que captura el CDU; {@code codigoBarras} es el EAN-13 que genera el sistema.
 * Ambos son únicos en la base de datos.
 */
public class Producto {

    private final int id;
    private final String codigo;
    private final String codigoBarras;
    private final String nombre;
    private final String tipo;
    private final String color;
    private final String talla;
    private final BigDecimal costoNeto;
    private final BigDecimal precioVenta;
    private final String proveedor;

    public Producto(int id, String codigo, String codigoBarras, String nombre, String tipo, String color,
                    String talla, BigDecimal costoNeto, BigDecimal precioVenta, String proveedor) {
        this.id = id;
        this.codigo = codigo;
        this.codigoBarras = codigoBarras;
        this.nombre = nombre;
        this.tipo = tipo;
        this.color = color;
        this.talla = talla;
        this.costoNeto = costoNeto;
        this.precioVenta = precioVenta;
        this.proveedor = proveedor;
    }

    public int getId() { return id; }
    public String getCodigo() { return codigo; }
    public String getCodigoBarras() { return codigoBarras; }
    public String getNombre() { return nombre; }
    public String getTipo() { return tipo; }
    public String getColor() { return color; }
    public String getTalla() { return talla; }
    public BigDecimal getCostoNeto() { return costoNeto; }
    public BigDecimal getPrecioVenta() { return precioVenta; }
    public String getProveedor() { return proveedor; }

    @Override
    public String toString() {
        return "Producto{id=" + id + ", codigo='" + codigo + "', codigoBarras='" + codigoBarras
                + "', nombre='" + nombre + "'}";
    }
}
