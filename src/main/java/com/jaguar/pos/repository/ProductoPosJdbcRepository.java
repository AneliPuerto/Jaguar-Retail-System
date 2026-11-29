package com.jaguar.pos.repository;

import com.jaguar.pos.domain.ProductoPOS;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class ProductoPosJdbcRepository {
    private final JdbcTemplate jdbc;

    public ProductoPosJdbcRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<ProductoPOS> buscarPorCodigoONombre(long bodegaId, String termino) {
        if (termino == null || termino.isBlank()) return List.of();
        String limpio = termino.trim();
        String sql = """
                SELECT p.id, p.codigo_barras, p.nombre, p.precio_venta,
                       COALESCE(e.cantidad, 0) AS existencia
                FROM productos p
                LEFT JOIN existencias e
                  ON e.producto_id = p.id AND e.bodega_id = ?
                WHERE p.codigo_barras = ? OR LOWER(p.nombre) LIKE LOWER(?)
                ORDER BY CASE WHEN p.codigo_barras = ? THEN 0 ELSE 1 END, p.nombre
                FETCH FIRST 10 ROWS ONLY
                """;
        return jdbc.query(sql, (rs, row) -> new ProductoPOS(
                rs.getLong("id"),
                rs.getString("codigo_barras"),
                rs.getString("nombre"),
                rs.getBigDecimal("precio_venta"),
                rs.getInt("existencia"),
                null),
                bodegaId, limpio, "%" + limpio + "%", limpio);
    }

    public ProductoPOS buscarPorIdEnBodega(long productoId, long bodegaId) {
        String sql = """
                SELECT p.id, p.codigo_barras, p.nombre, p.precio_venta,
                       COALESCE(e.cantidad, 0) AS existencia
                FROM productos p
                LEFT JOIN existencias e
                  ON e.producto_id = p.id AND e.bodega_id = ?
                WHERE p.id = ?
                """;
        return jdbc.query(sql, (rs, row) -> new ProductoPOS(
                        rs.getLong("id"), rs.getString("codigo_barras"), rs.getString("nombre"),
                        rs.getBigDecimal("precio_venta"), rs.getInt("existencia"), null),
                bodegaId, productoId).stream().findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el producto."));
    }

}

