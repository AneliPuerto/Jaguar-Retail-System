package com.jaguar.modelo;

/** Personal de Ventas CDU: administra el almacén central, traspasos, POS y consulta de cuentas. */
public class CDU extends Usuario {

    public CDU(int id, String nombre, String usuario, int bodegaId) {
        super(id, nombre, usuario, Rol.VENTAS_CDU, bodegaId);
    }
}
