package com.jaguar.controller; 
import com.jaguar.sesion.AlmacenSesion;
import com.jaguar.sesion.Sesion;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

@Controller
public class InicioController {

    private final AlmacenSesion almacenSesion;

    public InicioController(AlmacenSesion almacenSesion) {
        this.almacenSesion = almacenSesion;
    }

    public String mostrarInicio(Model model) {

        // Obtener la sesión del usuario
        Sesion sesion = almacenSesion.obtener().orElse(null);

        // Si no hay sesión, regresar al login
        if (sesion == null) {
            return "redirect:/login";
        }

        // Datos de la pantalla
        model.addAttribute(
            "sistema",
            "Jaguar Retail System"
        );

        model.addAttribute(
            "mensaje",
            "Pantalla de ejemplo del patrón MVC."
        );

        return "inicio";
    }
}
