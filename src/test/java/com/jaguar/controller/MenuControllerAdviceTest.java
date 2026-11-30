package com.jaguar.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jaguar.modelo.AdmonCentral;
import com.jaguar.modelo.CDU;
import com.jaguar.modelo.Rol;
import com.jaguar.modelo.UsuarioSucursal;
import com.jaguar.sesion.AlmacenSesionMemoria;
import com.jaguar.sesion.Sesion;
import org.junit.jupiter.api.Test;
import org.springframework.ui.ConcurrentModel;

class MenuControllerAdviceTest {

    private static ConcurrentModel menuDe(Sesion sesion) {
        var almacen = new AlmacenSesionMemoria();
        if (sesion != null) almacen.guardar(sesion);
        var modelo = new ConcurrentModel();
        new MenuControllerAdvice(almacen).agregarPermisosMenu(modelo);
        new DatosSesionControllerAdvice(almacen).agregarDatosSesion(modelo);
        return modelo;
    }

    @Test
    void lasSucursalesVenElPuntoDeVentaPeroNoLasCuentas() {
        var m = menuDe(new Sesion(new UsuarioSucursal(3, "Ventas Sociales", "ventas_sociales", Rol.VENTAS_SOCIALES, 2)));
        assertEquals(true, m.getAttribute("puedeUsarPOS"));
        assertEquals(false, m.getAttribute("puedeConsultarCuentas"));
        assertEquals(false, m.getAttribute("puedeLiquidarCuenta"));
        assertEquals("Ventas Sociales", m.getAttribute("rolUsuarioSesion"));
    }

    @Test
    void soloElAdministradorCentralVeYLiquidaCuentas() {
        var m = menuDe(new Sesion(new AdmonCentral(1, "Administrador Central", "admin")));
        assertEquals(true, m.getAttribute("puedeLiquidarCuenta"));
        assertEquals(false, m.getAttribute("puedeUsarPOS"));
        assertEquals("Administrador Central", m.getAttribute("nombreUsuarioSesion"));
    }

    @Test
    void elCduPuedeVenderYTraspasar() {
        var m = menuDe(new Sesion(new CDU(2, "Ventas CDU", "ventas_cdu", 1)));
        assertEquals(true, m.getAttribute("puedeUsarPOS"));
        assertEquals(true, m.getAttribute("puedeTraspasarMercancia"));
    }

    @Test
    void sinSesionElModeloNoTrampeaPermisos() {
        var m = menuDe(null);
        assertFalse(m.containsAttribute("puedeUsarPOS"));
        assertFalse(m.containsAttribute("nombreUsuarioSesion"));
        assertTrue(m.asMap().isEmpty());
    }
}
