package com.jaguar.controller;

import com.jaguar.pos.domain.TicketVenta;
import com.jaguar.pos.service.TicketPosService;
import com.jaguar.sesion.AlmacenSesion;
import com.jaguar.sesion.Sesion;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

/** Ticket imprimible (80 mm) de una venta ya guardada (vista {@code ticket}). */
@Controller
public class TicketController {

    private final AlmacenSesion almacenSesion;
    private final TicketPosService tickets;
    private final String instruccionesFacturacion;

    public TicketController(AlmacenSesion almacenSesion, TicketPosService tickets,
                            @Value("${jaguar.ticket.facturacion}") String instruccionesFacturacion) {
        this.almacenSesion = almacenSesion;
        this.tickets = tickets;
        this.instruccionesFacturacion = instruccionesFacturacion;
    }

    public String mostrarTicket(long ventaId, Model model) {
        Sesion sesion = almacenSesion.obtener().orElse(null);
        if (sesion == null) {
            return "redirect:/login";
        }
        TicketVenta ticket = tickets.obtener(sesion, ventaId);
        model.addAttribute("sistema", "Jaguar Retail System");
        model.addAttribute("ticket", ticket);
        model.addAttribute("instruccionesFacturacion", instruccionesFacturacion);
        return "ticket";
    }
}
