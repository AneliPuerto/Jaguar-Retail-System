package com.jaguar.inventario;

/**
 * Lo que la pantalla de inventario necesita saber de la sesión para mostrar u ocultar secciones.
 * Es solo para la interfaz: el servidor vuelve a validar cada operación con {@code Permisos.exigir}.
 */
public record PerfilInventario(
        String nombre,
        String rol,
        Integer almacenId,
        String almacenNombre,
        boolean veTodosLosAlmacenes,
        boolean puedeRegistrarProducto,
        boolean puedeTraspasar) { }
