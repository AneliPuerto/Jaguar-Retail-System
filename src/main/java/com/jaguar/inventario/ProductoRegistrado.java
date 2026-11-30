package com.jaguar.inventario;

import com.jaguar.modelo.Almacen;
import com.jaguar.modelo.Producto;

/** Respuesta del alta: el producto guardado (con su código de barras generado) y su existencia inicial. */
public record ProductoRegistrado(String mensaje, Producto producto, Almacen almacen, int existenciaInicial) { }
