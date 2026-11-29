package com.jaguar.modelo;

/** Personal de Ventas Sociales o Ventas Matemáticas: POS e inventario de su propia bodega. */
public class UsuarioSucursal extends Usuario {

    public UsuarioSucursal(int id, String nombre, String usuario, Rol rol, int bodegaId) {
        super(id, nombre, usuario, rol, bodegaId);
        if (rol != Rol.VENTAS_SOCIALES && rol != Rol.VENTAS_MATEMATICAS) {
            throw new IllegalArgumentException("Rol no válido para UsuarioSucursal: " + rol);
        }
    }

    /** Equivale al atributo {@code idSucursal} del diagrama de clases. */
    public int getIdSucursal() {
        return getBodegaId();
    }
}
