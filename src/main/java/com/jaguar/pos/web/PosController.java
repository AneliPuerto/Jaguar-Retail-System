package com.jaguar.pos.web;

import jakarta.servlet.http.HttpSession;
import com.jaguar.pos.domain.CarritoVenta;
import com.jaguar.pos.domain.DatosInteruady;
import com.jaguar.pos.domain.DetalleVenta;
import com.jaguar.pos.domain.MetodoPago;
import com.jaguar.pos.domain.ProductoPOS;
import com.jaguar.pos.domain.ResumenVenta;
import com.jaguar.pos.domain.SesionPOS;
import com.jaguar.pos.domain.VentaConfirmada;
import com.jaguar.pos.service.VentaPosService;
import com.jaguar.modelo.Rol;
import com.jaguar.sesion.Sesion;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/pos")
public class PosController {
    private static final String CARRITO_SESION = "carritoPos";
    private final VentaPosService ventas;

    public PosController(VentaPosService ventas) {
        this.ventas = ventas;
    }

    @GetMapping("/productos")
    public List<ProductoPOS> buscarProductos(@RequestParam String q, HttpSession httpSession) {
        return ventas.buscarProductos(obtenerSesion(httpSession), q);
    }

    @GetMapping("/carrito")
    public CarritoResponse obtenerCarrito(HttpSession httpSession) {
        obtenerSesion(httpSession);
        CarritoVenta carrito = obtenerCarritoSesion(httpSession);
        List<DetalleVenta> detalles = carrito.obtenerDetalles();
        ResumenVenta totales = detalles.isEmpty()
                ? new ResumenVenta(BigDecimal.ZERO.setScale(2), BigDecimal.ZERO.setScale(2), BigDecimal.ZERO.setScale(2))
                : carrito.calcularTotales();
        return new CarritoResponse(detalles, totales);
    }

    @PostMapping("/carrito/productos")
    public CarritoResponse agregarProducto(@RequestBody AgregarProductoRequest request, HttpSession httpSession) {
        SesionPOS sesion = obtenerSesion(httpSession);
        CarritoVenta carrito = obtenerCarritoSesion(httpSession);
        ventas.agregarAlCarrito(sesion, carrito, request.productoId(), request.cantidad());
        return obtenerCarrito(httpSession);
    }

    @PatchMapping("/carrito/productos/{productoId}")
    public CarritoResponse cambiarCantidad(@PathVariable long productoId,
                                          @RequestBody CantidadRequest request,
                                          HttpSession httpSession) {
        obtenerSesion(httpSession);
        CarritoVenta carrito = obtenerCarritoSesion(httpSession);
        carrito.cambiarCantidad(productoId, request.cantidad());
        return obtenerCarrito(httpSession);
    }

    @DeleteMapping("/carrito/productos/{productoId}")
    public CarritoResponse quitarProducto(@PathVariable long productoId, HttpSession httpSession) {
        obtenerSesion(httpSession);
        CarritoVenta carrito = obtenerCarritoSesion(httpSession);
        carrito.quitarProducto(productoId);
        return obtenerCarrito(httpSession);
    }

    @PostMapping("/cobrar")
    public VentaConfirmada cobrar(@RequestBody CobroRequest request, HttpSession httpSession) {
        SesionPOS sesion = obtenerSesion(httpSession);
        CarritoVenta carrito = obtenerCarritoSesion(httpSession);
        DatosInteruady datos = request.metodoPago() == MetodoPago.INTERUADY
                ? new DatosInteruady(request.dependencia(), request.cpResponsable(), request.solicitanteAutoriza())
                : null;
        VentaConfirmada confirmada = ventas.confirmarVenta(sesion, carrito, request.metodoPago(), datos);
        carrito.limpiar();
        return confirmada;
    }

    private CarritoVenta obtenerCarritoSesion(HttpSession session) {
        Object existente = session.getAttribute(CARRITO_SESION);
        if (existente instanceof CarritoVenta carrito) return carrito;
        CarritoVenta nuevo = new CarritoVenta();
        session.setAttribute(CARRITO_SESION, nuevo);
        return nuevo;
    }

    /** Lee la sesión creada por autenticación; admite el contrato por atributos documentado para issue #48. */
    private SesionPOS obtenerSesion(HttpSession session) {
        Object sesionAutenticada = session.getAttribute("sesion");
        Object id;
        Object nombre;
        Object bodegaId;
        Object rol;
        if (sesionAutenticada instanceof Sesion sesion) {
            id = sesion.getIdUsuario();
            nombre = sesion.getNombre();
            bodegaId = sesion.getBodegaId();
            rol = sesion.getRol();
        } else {
            id = session.getAttribute("usuarioId");
            nombre = session.getAttribute("nombre");
            bodegaId = session.getAttribute("bodegaId");
            rol = session.getAttribute("rol");
        }
        if (!(id instanceof Number) || !(nombre instanceof String)
                || !(rol instanceof Rol) && !(rol instanceof String)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Inicia sesión para usar el punto de venta.");
        }
        try {
            Rol rolUsuario = rol instanceof Rol r ? r : SesionPOS.rolDesde((String) rol);
            Integer bodegaAsignadaId = bodegaId instanceof Number numero ? numero.intValue() : null;
            return ventas.crearSesionPOS(((Number) id).intValue(), (String) nombre,
                    rolUsuario, bodegaAsignadaId);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, ex.getMessage());
        }
    }

    public record AgregarProductoRequest(long productoId, int cantidad) { }
    public record CantidadRequest(int cantidad) { }
    public record CobroRequest(MetodoPago metodoPago, String dependencia,
                               String cpResponsable, String solicitanteAutoriza) { }
    public record CarritoResponse(List<DetalleVenta> detalles, ResumenVenta totales) { }
}

