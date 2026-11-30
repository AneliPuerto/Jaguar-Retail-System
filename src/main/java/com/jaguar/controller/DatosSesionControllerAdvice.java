package com.jaguar.controller;

import com.jaguar.sesion.AlmacenSesion;
import com.jaguar.sesion.Sesion;

import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class DatosSesionControllerAdvice {

    private final AlmacenSesion almacenSesion;

    public DatosSesionControllerAdvice(AlmacenSesion almacenSesion) {
        this.almacenSesion = almacenSesion;
    }

    @ModelAttribute
    public void agregarDatosSesion(Model model) {

        Sesion sesion = almacenSesion.obtener().orElse(null);

        if (sesion != null) {
            model.addAttribute(
                "nombreUsuarioSesion",
                sesion.getNombre()
            );

            model.addAttribute(
                "rolUsuarioSesion",
                sesion.getRol().getEtiqueta()
            );
        }
    }
}

