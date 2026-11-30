package com.jaguar.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Enrutador: recibe la URL, llama al controlador correspondiente y devuelve el nombre de su vista.
 * Para añadir una pantalla: un controlador, una vista en {@code templates/} y un método aquí.
 * (La API JSON del POS, {@code /api/pos/**}, y {@code /health} tienen sus propios controladores.)
 */
@Controller
public class EnrutadorWeb {

    private final InicioController inicioController;
    private final LoginController loginController;
    private final PosPantallaController posController;
    private final TicketController ticketController;

    public EnrutadorWeb(InicioController inicioController, LoginController loginController,
                        PosPantallaController posController, TicketController ticketController) {
        this.inicioController = inicioController;
        this.loginController = loginController;
        this.posController = posController;
        this.ticketController = ticketController;
    }

    @GetMapping({"/", "/inicio"})
    public String inicio(Model model) {
        return inicioController.mostrarInicio(model);
    }

    @GetMapping("/login")
    public String mostrarLogin() {
        return loginController.mostrarLogin();
    }

    @PostMapping("/login")
    public String iniciarSesion(@RequestParam("nombreUsuario") String nombreUsuario,
                                @RequestParam("contrasena") String contrasena, Model model) {
        return loginController.iniciarSesion(nombreUsuario, contrasena, model);
    }

    @PostMapping("/logout")
    public String cerrarSesion(RedirectAttributes atributos) {
        return loginController.cerrarSesion(atributos);
    }

    @GetMapping("/pos")
    public String pos(Model model) {
        return posController.mostrarPos(model);
    }

    @GetMapping("/ticket/{ventaId}")
    public String ticket(@PathVariable("ventaId") long ventaId, Model model) {
        return ticketController.mostrarTicket(ventaId, model);
    }
}
