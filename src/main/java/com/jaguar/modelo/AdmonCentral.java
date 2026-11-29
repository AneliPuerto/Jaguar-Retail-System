package com.jaguar.modelo;

/** Administrador Central: único rol que puede liquidar cuentas por cobrar. */
public class AdmonCentral extends Usuario {

    public AdmonCentral(int id, String nombre, String usuario) {
        super(id, nombre, usuario, Rol.ADMINISTRADOR_CENTRAL, null);
    }
}
