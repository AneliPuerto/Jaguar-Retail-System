package com.jaguar.controller;

import com.jaguar.seguridad.Accion;
import com.jaguar.seguridad.Permisos;
import com.jaguar.sesion.AlmacenSesion;
import com.jaguar.sesion.Sesion;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

/** Pantalla del punto de venta (vista {@code pos}). Los datos los trae pos.js desde la API {@code /api/pos}. */
@Controller
public class PosPantallaController {

    private final AlmacenSesion almacenSesion;

    public PosPantallaController(AlmacenSesion almacenSesion) {
        this.almacenSesion = almacenSesion;
    }

    public String mostrarPos(Model model) {
        Sesion sesion = almacenSesion.obtener().orElse(null);
        if (sesion == null) {
            return "redirect:/login";
        }
        Permisos.exigir(sesion.getRol(), Accion.USAR_POS); // 403 si el rol no puede usar el POS
        model.addAttribute("sistema", "Jaguar Retail System");
        return "pos";
    }
}
