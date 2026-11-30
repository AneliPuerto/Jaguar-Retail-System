package com.jaguar.pos.repository;

import com.jaguar.modelo.CuentaPorCobrar;
import com.jaguar.modelo.CuentaPorCobrar.Estado;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class CuentaPorCobrarJdbcRepository {

    private final JdbcTemplate jdbc;

    public CuentaPorCobrarJdbcRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<CuentaPorCobrar> listarTodas() {
        return jdbc.query("""
                SELECT c.id,
                       c.venta_id,
                       c.dependencia,
                       c.cp_responsable,
                       c.solicitante,
                       v.total AS monto,
                       c.estado,
                       c.fecha_liquidacion
                FROM cuentas_por_cobrar c
                JOIN ventas v ON v.id = c.venta_id
                ORDER BY CASE WHEN c.estado = 'Pendiente' THEN 0 ELSE 1 END, c.id DESC
                """, (rs, rowNum) -> mapear(rs));
    }

    public boolean liquidarSiPendiente(long cuentaId, Instant fechaLiquidacion) {
        int actualizadas = jdbc.update("""
                UPDATE cuentas_por_cobrar
                SET estado = 'Liquidada',
                    fecha_liquidacion = ?
                WHERE id = ?
                  AND estado = 'Pendiente'
                  AND fecha_liquidacion IS NULL
                """, Timestamp.from(fechaLiquidacion), cuentaId);
        return actualizadas == 1;
    }

    private CuentaPorCobrar mapear(ResultSet rs) throws SQLException {
        Timestamp fechaLiquidacionTs = rs.getTimestamp("fecha_liquidacion");
        Instant fechaLiquidacion = fechaLiquidacionTs != null ? fechaLiquidacionTs.toInstant() : null;
        return new CuentaPorCobrar(
                rs.getLong("id"),
                rs.getLong("venta_id"),
                rs.getString("dependencia"),
                rs.getString("cp_responsable"),
                rs.getString("solicitante"),
                rs.getBigDecimal("monto"),
                Estado.desdeBD(rs.getString("estado")),
                fechaLiquidacion);
    }
}