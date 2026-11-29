package com.jaguar.pos.service;

import com.jaguar.pos.domain.CarritoVenta;
import com.jaguar.pos.domain.DatosInteruady;
import com.jaguar.pos.domain.DetalleVenta;
import com.jaguar.pos.domain.MetodoPago;
import com.jaguar.pos.domain.ProductoPOS;
import com.jaguar.pos.domain.SesionPOS;
import com.jaguar.pos.domain.Venta;
import com.jaguar.pos.domain.VentaConfirmada;
import com.jaguar.pos.repository.ProductoPosJdbcRepository;
import com.jaguar.pos.repository.VentaPosJdbcRepository;
import com.jaguar.modelo.Rol;
import com.jaguar.seguridad.Accion;
import com.jaguar.seguridad.Permisos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class VentaPosService {
    private final ProductoPosJdbcRepository productos;
    private final VentaPosJdbcRepository ventas;

    public VentaPosService(ProductoPosJdbcRepository productos, VentaPosJdbcRepository ventas) {
        this.productos = productos;
        this.ventas = ventas;
    }

    /** Construye el contexto de venta desde la sesión del vendedor y su bodega asignada. */
    public SesionPOS crearSesionPOS(int usuarioId, String nombre, Rol rol, Integer bodegaAsignadaId) {
        if (usuarioId <= 0 || nombre == null || nombre.isBlank() || rol == null) {
            throw new IllegalArgumentException("La sesión de venta no es válida.");
        }
        Permisos.exigir(rol, Accion.USAR_POS);
        if (bodegaAsignadaId == null || bodegaAsignadaId <= 0) {
            throw new IllegalArgumentException("El usuario de venta no tiene una bodega asignada.");
        }
        Permisos.exigirConsultaBodega(rol, bodegaAsignadaId, bodegaAsignadaId);

        return new SesionPOS(usuarioId, nombre, bodegaAsignadaId, rol.getEtiqueta());
    }

    public List<ProductoPOS> buscarProductos(SesionPOS sesion, String termino) {
        validarPermisoPos(sesion);
        return productos.buscarPorCodigoONombre(sesion.bodegaId(), termino);
    }

    public void agregarAlCarrito(SesionPOS sesion, CarritoVenta carrito, long productoId, int cantidad) {
        validarPermisoPos(sesion);
        ProductoPOS producto = productos.buscarPorIdEnBodega(productoId, sesion.bodegaId());
        carrito.agregarProducto(producto, cantidad);
    }

    @Transactional
    public VentaConfirmada confirmarVenta(SesionPOS sesion, CarritoVenta carrito,
                                         MetodoPago metodoPago, DatosInteruady interuady) {
        validarPermisoPos(sesion);
        if (carrito.estaVacio()) throw new IllegalStateException("Agrega al menos un producto antes de cobrar.");
        if (metodoPago == null) throw new IllegalArgumentException("Selecciona el método de pago.");
        if (metodoPago == MetodoPago.INTERUADY && interuady == null) {
            throw new IllegalArgumentException("Completa los datos de Interuady antes de cobrar.");
        }
        if (metodoPago != MetodoPago.INTERUADY && interuady != null) {
            throw new IllegalArgumentException("Los datos de Interuady solo aplican a ese método de pago.");
        }

        List<DetalleVenta> detalles = carrito.obtenerDetalles();
        Venta venta = Venta.nueva(sesion, metodoPago, detalles, interuady);
        return ventas.guardar(venta);
    }

    private static void validarPermisoPos(SesionPOS sesion) {
        if (sesion == null) throw new IllegalArgumentException("Inicia sesión para usar el punto de venta.");
        Permisos.exigir(sesion.rolSistema(), Accion.USAR_POS);
    }
}

