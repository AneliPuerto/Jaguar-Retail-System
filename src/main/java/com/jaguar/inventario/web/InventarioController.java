package com.jaguar.inventario.web;

import com.jaguar.inventario.ConsultaInventario;
import com.jaguar.inventario.NuevoProducto;
import com.jaguar.inventario.PerfilInventario;
import com.jaguar.inventario.ProductoRegistrado;
import com.jaguar.inventario.ResultadoTraspaso;
import com.jaguar.inventario.ServicioInventario;
import com.jaguar.inventario.SolicitudTraspaso;
import com.jaguar.modelo.Almacen;
import jakarta.servlet.http.HttpSession;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints HTTP del inventario (Tarea 2). Solo traduce HTTP ⇄ servicio: los permisos y la visibilidad por rol
 * se validan en {@link ServicioInventario} con la {@code Sesion} del usuario.
 */
@RestController
@RequestMapping("/api/inventario")
public class InventarioController {

    private final ServicioInventario servicio;

    public InventarioController(ServicioInventario servicio) {
        this.servicio = servicio;
    }

    /** Nombre, rol, almacén y secciones disponibles para la sesión actual. */
    @GetMapping("/perfil")
    public PerfilInventario perfil(HttpSession http) {
        return servicio.perfil(SesionHttp.leer(http));
    }

    /** Almacenes visibles para la sesión (todos para Administrador Central y CDU; si no, el propio). */
    @GetMapping("/almacenes")
    public List<Almacen> almacenes(HttpSession http) {
        return servicio.almacenesVisibles(SesionHttp.leer(http));
    }

    /** Tabla de existencias; {@code q} filtra por código de barras exacto o por nombre. */
    @GetMapping
    public ConsultaInventario consultar(@RequestParam(name = "q", required = false) String q, HttpSession http) {
        return servicio.consultarInventario(SesionHttp.leer(http), q);
    }

    /** Alta de producto con existencia inicial (solo CDU). */
    @PostMapping("/productos")
    public ResponseEntity<ProductoRegistrado> registrarProducto(@RequestBody NuevoProducto datos, HttpSession http) {
        return ResponseEntity.status(HttpStatus.CREATED).body(servicio.registrarProducto(SesionHttp.leer(http), datos));
    }

    /** Traspaso desde el almacén del CDU hacia otro almacén (solo CDU). */
    @PostMapping("/traspasos")
    public ResultadoTraspaso traspasar(@RequestBody SolicitudTraspaso solicitud, HttpSession http) {
        return servicio.traspasar(SesionHttp.leer(http), solicitud);
    }
}
