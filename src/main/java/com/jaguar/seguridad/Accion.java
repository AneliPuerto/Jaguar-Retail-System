package com.jaguar.seguridad;

/** Acciones del sistema sujetas a control de permisos. */
public enum Accion {
    /** Modificar existencias dentro del alcance asignado al rol. */
    GESTIONAR_INVENTARIO,
    /** Ver existencias de cualquier bodega. */
    CONSULTAR_INVENTARIO_GLOBAL,
    /** Ver existencias de la bodega asignada al usuario. */
    CONSULTAR_INVENTARIO_PROPIO,
    /** Traspasar mercancía entre bodegas. */
    TRASPASAR_MERCANCIA,
    /** Operar el punto de venta. */
    USAR_POS,
    /** Ver cuentas por cobrar. */
    CONSULTAR_CUENTAS,
    /** Marcar una cuenta por cobrar como liquidada. */
    LIQUIDAR_CUENTA
}
