package com.jaguar.pos.service;

import com.jaguar.pos.domain.TicketVenta;
import com.jaguar.pos.repository.TicketPosJdbcRepository;
import com.jaguar.seguridad.Permisos;
import com.jaguar.sesion.Sesion;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TicketPosService {

    private final TicketPosJdbcRepository repositorio;

    public TicketPosService(TicketPosJdbcRepository repositorio) {
        this.repositorio = repositorio;
    }

    /**
     * El ticket de una venta. Solo lo ve quien puede consultar la bodega donde se vendió:
     * el Administrador Central (global) o el personal de esa misma bodega.
     */
    public TicketVenta obtener(Sesion sesion, long ventaId) {
        TicketVenta ticket = repositorio.buscarPorFolio(ventaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No existe la venta " + ventaId + "."));
        Permisos.exigirConsultaBodega(sesion.getRol(), sesion.getBodegaId(), (int) ticket.bodegaId());
        return ticket;
    }
}
