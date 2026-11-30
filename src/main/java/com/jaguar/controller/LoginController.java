package com.jaguar.controller;

import com.jaguar.sesion.AlmacenSesion;
import com.jaguar.sesion.ServicioAutenticacion;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Inicio y cierre de sesión. Las rutas las define {@link EnrutadorWeb}; aquí solo está la lógica de cada pantalla. */
@Controller
public class LoginController {

    private final ServicioAutenticacion servicioAutenticacion;
    private final AlmacenSesion almacenSesion;

    public LoginController(ServicioAutenticacion servicioAutenticacion, AlmacenSesion almacenSesion) {
        this.servicioAutenticacion = servicioAutenticacion;
        this.almacenSesion = almacenSesion;
    }

    public String mostrarLogin() {
        return almacenSesion.obtener().isPresent() ? "redirect:/inicio" : "login";
    }

    public String iniciarSesion(String nombreUsuario, String contrasena, Model model) {
        try {
            if (servicioAutenticacion.iniciarSesion(nombreUsuario, contrasena, almacenSesion).isPresent()) {
                return "redirect:/inicio";
            }
            // Mismo mensaje exista o no el usuario: no se revela cuáles existen.
            model.addAttribute("error", "Usuario o contraseña incorrectos.");
        } catch (RuntimeException e) {
            model.addAttribute("error", "No fue posible iniciar sesión. Verifica la conexión con el sistema.");
        }
        return "login";
    }

    public String cerrarSesion(RedirectAttributes atributos) {
        servicioAutenticacion.cerrarSesion(almacenSesion);
        atributos.addFlashAttribute("mensaje", "La sesión se cerró correctamente.");
        return "redirect:/login";
    }
}
