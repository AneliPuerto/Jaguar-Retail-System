package com.jaguar.pos.repository;

import com.jaguar.pos.domain.DatosInteruady;
import com.jaguar.pos.domain.DetalleVenta;
import com.jaguar.pos.domain.MetodoPago;
import com.jaguar.pos.domain.Venta;
import com.jaguar.pos.domain.VentaConfirmada;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.time.LocalTime;
import java.time.ZoneOffset;

@Repository
public class VentaPosJdbcRepository {
    private final JdbcTemplate jdbc;

    public VentaPosJdbcRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public VentaConfirmada guardar(Venta venta) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement statement = connection.prepareStatement("""
                    INSERT INTO ventas (fecha, bodega_id, usuario_id, subtotal, iva, total, metodo_pago)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    """, new String[]{"id"});
            statement.setObject(1, venta.fecha().atTime(LocalTime.MIDNIGHT).atOffset(ZoneOffset.UTC));
            statement.setLong(2, venta.bodegaId());
            statement.setLong(3, venta.usuarioId());
            statement.setBigDecimal(4, venta.totales().subtotal());
            statement.setBigDecimal(5, venta.totales().iva());
            statement.setBigDecimal(6, venta.totales().total());
            statement.setString(7, venta.metodoPago().valorBD());
            return statement;
        }, keyHolder);

        Number idGenerado = keyHolder.getKey();
        if (idGenerado == null) throw new IllegalStateException("La base de datos no devolvió el folio de venta.");
        long ventaId = idGenerado.longValue();

        for (DetalleVenta detalle : venta.detalles()) {
            int filas = jdbc.update("""
                            UPDATE existencias
                            SET cantidad = cantidad - ?
                            WHERE producto_id = ? AND bodega_id = ? AND cantidad >= ?
                            """,
                    detalle.cantidad(), detalle.productoId(), venta.bodegaId(), detalle.cantidad());
            if (filas != 1) {
                throw new IllegalStateException("Existencia insuficiente o no registrada para " + detalle.nombreProducto() + ".");
            }

            jdbc.update("""
                            INSERT INTO detalle_venta (venta_id, producto_id, cantidad, precio_unitario)
                            VALUES (?, ?, ?, ?)
                            """,
                    ventaId, detalle.productoId(), detalle.cantidad(), detalle.precioUnitarioConIva());
        }

        if (venta.metodoPago() == MetodoPago.INTERUADY) {
            DatosInteruady interuady = venta.datosInteruady();
            jdbc.update("""
                            INSERT INTO cuentas_por_cobrar
                                (venta_id, dependencia, cp_responsable, solicitante, estado, fecha_liquidacion)
                            VALUES (?, ?, ?, ?, 'Pendiente', NULL)
                            """,
                    ventaId, interuady.dependencia(), interuady.cpResponsable(), interuady.solicitanteAutoriza());
        }

        return new VentaConfirmada(ventaId, venta.fecha(), venta.nombreUsuario(), venta.bodegaId(),
                venta.metodoPago(), venta.detalles(), venta.totales());
    }
}

