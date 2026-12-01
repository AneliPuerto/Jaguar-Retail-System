package com.jaguar.inventario;

import com.jaguar.modelo.AdmonCentral;
import com.jaguar.modelo.CDU;
import com.jaguar.modelo.Rol;
import com.jaguar.modelo.UsuarioSucursal;
import com.jaguar.sesion.Sesion;

/** Sesiones de los 4 usuarios del seed (mismos ids, roles y bodegas). */
final class Sesiones {

    private Sesiones() { }

    static Sesion admin() {
        return new Sesion(new AdmonCentral(1, "Administrador Central", "admin"));
    }

    static Sesion cdu() {
        return new Sesion(new CDU(2, "Ventas CDU", "ventas_cdu", 1));
    }

    static Sesion sociales() {
        return new Sesion(new UsuarioSucursal(3, "Ventas Sociales", "ventas_sociales", Rol.VENTAS_SOCIALES, 2));
    }

    static Sesion matematicas() {
        return new Sesion(new UsuarioSucursal(4, "Ventas Matemáticas", "ventas_matematicas", Rol.VENTAS_MATEMATICAS, 3));
    }
}
