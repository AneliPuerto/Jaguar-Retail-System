package com.jaguar.controller;

import com.jaguar.seguridad.Accion;
import com.jaguar.seguridad.Permisos;
import com.jaguar.sesion.AlmacenSesion;
import com.jaguar.sesion.Sesion;

import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class MenuControllerAdvice {

    private final AlmacenSesion almacenSesion;

    public MenuControllerAdvice(AlmacenSesion almacenSesion) {
        this.almacenSesion = almacenSesion;
    }

    @ModelAttribute
    public void agregarPermisosMenu(Model model) {

        Sesion sesion = almacenSesion.obtener().orElse(null);

        if (sesion == null) {
            return;
        }

        var rol = sesion.getRol();

        model.addAttribute("puedeGestionarInventario",
                Permisos.puede(rol, Accion.GESTIONAR_INVENTARIO));

        model.addAttribute("puedeConsultarInventarioGlobal",
                Permisos.puede(rol, Accion.CONSULTAR_INVENTARIO_GLOBAL));

        model.addAttribute("puedeConsultarInventarioPropio",
                Permisos.puede(rol, Accion.CONSULTAR_INVENTARIO_PROPIO));

        model.addAttribute("puedeTraspasarMercancia",
                Permisos.puede(rol, Accion.TRASPASAR_MERCANCIA));

        model.addAttribute("puedeUsarPOS",
                Permisos.puede(rol, Accion.USAR_POS));

        model.addAttribute("puedeConsultarCuentas",
                Permisos.puede(rol, Accion.CONSULTAR_CUENTAS));

        model.addAttribute("puedeLiquidarCuenta",
                Permisos.puede(rol, Accion.LIQUIDAR_CUENTA));
    }
}
