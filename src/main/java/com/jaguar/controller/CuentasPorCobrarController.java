package com.jaguar.controller;

import com.jaguar.modelo.CuentaPorCobrar;
import com.jaguar.pos.service.CuentaPorCobrarService;
import com.jaguar.seguridad.AccesoDenegadoException;
import com.jaguar.seguridad.Accion;
import com.jaguar.seguridad.Permisos;
import com.jaguar.sesion.AlmacenSesion;
import com.jaguar.sesion.Sesion;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class CuentasPorCobrarController {

    private final AlmacenSesion almacenSesion;
    private final CuentaPorCobrarService servicio;

    public CuentasPorCobrarController(AlmacenSesion almacenSesion, CuentaPorCobrarService servicio) {
        this.almacenSesion = almacenSesion;
        this.servicio = servicio;
    }

    @GetMapping({"/cuentas", "/cuentas/liquidar"})
    public String mostrarCuentas(Model model) {
        Sesion sesion = almacenSesion.obtener().orElse(null);
        if (sesion == null) {
            return "redirect:/login";
        }
        List<CuentaPorCobrar> cuentas = servicio.listar(sesion);
        model.addAttribute("sistema", "Jaguar Retail System");
        model.addAttribute("cuentas", cuentas);
        model.addAttribute("esAdministradorCentral",
                Permisos.puede(sesion.getRol(), Accion.LIQUIDAR_CUENTA));
        return "cuentas";
    }

    @PostMapping("/cuentas/{id}/liquidar")
    public String liquidarCuenta(@PathVariable("id") long cuentaId, RedirectAttributes atributos) {
        Sesion sesion = almacenSesion.obtener().orElse(null);
        if (sesion == null) {
            return "redirect:/login";
        }
        try {
            servicio.liquidar(sesion, cuentaId);
            atributos.addFlashAttribute("mensajeExito", "Cuenta #" + cuentaId + " marcada como Liquidada.");
        } catch (IllegalStateException | IllegalArgumentException ex) {
            atributos.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/cuentas";
    }

    @ExceptionHandler(AccesoDenegadoException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String manejarAccesoDenegado(AccesoDenegadoException ex, Model model) {
        model.addAttribute("mensajeError", ex.getMessage());
        return "error/403";
    }
}