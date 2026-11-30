package com.jaguar.seguridad;

/** Acciones del sistema sujetas a control de permisos. */
public enum Accion {
    /** Modificar existencias dentro del alcance asignado al rol. */
    GESTIONAR_INVENTARIO,
    /** Ver existencias de cualquier bodega. */
    CONSULTAR_INVENTARIO_GLOBAL,
    /** Ver existencias de la bodega asignada al usuario. */
    CONSULTAR_INVENTARIO_PROPIO,
    /**
     * Tarea 2.3: ver la tabla de inventario con todos los almacenes y la columna de total global.
     * Es independiente de {@link #CONSULTAR_INVENTARIO_GLOBAL} para no cambiar la regla de {@code puedeConsultarBodega}
     * que usa el POS.
     */
    CONSULTAR_INVENTARIO_CONSOLIDADO,
    /** Tarea 2.2: dar de alta productos con su código de barras y existencia inicial. */
    REGISTRAR_PRODUCTO,
    /** Traspasar mercancía entre bodegas. */
    TRASPASAR_MERCANCIA,
    /** Operar el punto de venta. */
    USAR_POS,
    /** Ver cuentas por cobrar. */
    CONSULTAR_CUENTAS,
    /** Marcar una cuenta por cobrar como liquidada. */
    LIQUIDAR_CUENTA
}
