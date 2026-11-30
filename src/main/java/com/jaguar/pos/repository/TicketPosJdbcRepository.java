package com.jaguar.pos.repository;

import com.jaguar.pos.domain.DetalleVenta;
import com.jaguar.pos.domain.MetodoPago;
import com.jaguar.pos.domain.ResumenVenta;
import com.jaguar.pos.domain.TicketVenta;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Lee de la base una venta con su sucursal, vendedor y renglones para armar el ticket. */
@Repository
public class TicketPosJdbcRepository {

    private final JdbcTemplate jdbc;

    public TicketPosJdbcRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<TicketVenta> buscarPorFolio(long ventaId) {
        List<Cabecera> cabeceras = jdbc.query("""
                SELECT v.id, v.fecha, v.bodega_id, b.nombre AS sucursal, u.nombre AS vendedor, v.metodo_pago
                FROM ventas v
                JOIN bodegas b ON b.id = v.bodega_id
                JOIN usuarios u ON u.id = v.usuario_id
                WHERE v.id = ?
                """, (rs, fila) -> new Cabecera(
                        rs.getLong("id"),
                        rs.getObject("fecha", OffsetDateTime.class).withOffsetSameInstant(ZoneOffset.UTC).toLocalDate(),
                        rs.getLong("bodega_id"),
                        rs.getString("sucursal"),
                        rs.getString("vendedor"),
                        MetodoPago.desdeBD(rs.getString("metodo_pago"))), ventaId);
        if (cabeceras.isEmpty()) {
            return Optional.empty();
        }
        Cabecera cabecera = cabeceras.get(0);

        List<DetalleVenta> detalles = jdbc.query("""
                SELECT p.id, p.codigo_barras, p.nombre, d.cantidad, d.precio_unitario
                FROM detalle_venta d
                JOIN productos p ON p.id = d.producto_id
                WHERE d.venta_id = ?
                ORDER BY d.id
                """, (rs, fila) -> new DetalleVenta(
                        rs.getLong("id"),
                        rs.getString("codigo_barras"),
                        rs.getString("nombre"),
                        rs.getInt("cantidad"),
                        rs.getBigDecimal("precio_unitario")), ventaId);
        if (detalles.isEmpty()) {
            throw new IllegalStateException("La venta " + ventaId + " no tiene productos registrados.");
        }

        // Los totales NO se leen de las columnas de ventas: se recalculan con las mismas reglas que al cobrar.
        return Optional.of(new TicketVenta(cabecera.id(), cabecera.fecha(), cabecera.sucursal(), cabecera.bodegaId(),
                cabecera.vendedor(), cabecera.metodoPago(), detalles, ResumenVenta.desdeDetalles(detalles)));
    }

    private record Cabecera(long id, java.time.LocalDate fecha, long bodegaId, String sucursal,
                            String vendedor, MetodoPago metodoPago) { }
}
