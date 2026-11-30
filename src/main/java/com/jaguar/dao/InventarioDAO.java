package com.jaguar.dao;

import com.jaguar.db.BaseDatos;
import com.jaguar.db.MapeadorFila;
import com.jaguar.modelo.Almacen;
import com.jaguar.modelo.Inventario;
import java.sql.Connection;
import java.util.List;

/**
 * Acceso a la tabla {@code existencias} (existencia de cada producto por almacén).
 * Usa las mismas columnas que el POS ({@code cantidad}, {@code bodega_id}), así que ambos módulos ven el mismo stock.
 */
public class InventarioDAO {

    public static final String SQL_EXISTENCIA =
            "SELECT cantidad FROM existencias WHERE producto_id = ? AND bodega_id = ?";
    public static final String SQL_INSERTAR_EXISTENCIA =
            "INSERT INTO existencias (producto_id, bodega_id, cantidad) VALUES (?, ?, ?)";
    /** Crea la fila si el producto aún no existe en ese almacén, o suma a la existencia actual. */
    public static final String SQL_AUMENTAR =
            "INSERT INTO existencias (producto_id, bodega_id, cantidad) VALUES (?, ?, ?) "
            + "ON CONFLICT (producto_id, bodega_id) DO UPDATE SET cantidad = existencias.cantidad + EXCLUDED.cantidad";
    /** Descuento condicionado: si no alcanza la existencia no afecta ninguna fila (nunca queda negativa). */
    public static final String SQL_REDUCIR =
            "UPDATE existencias SET cantidad = cantidad - ? WHERE producto_id = ? AND bodega_id = ? AND cantidad >= ?";

    private static final String SELECT_INVENTARIO =
            "SELECT p.id, p.codigo, p.codigo_barras, p.nombre, p.tipo, p.color, p.talla, p.costo_neto, p.precio_venta, "
            + "p.proveedor, b.id AS almacen_id, b.nombre AS almacen_nombre, e.cantidad "
            + "FROM existencias e JOIN productos p ON p.id = e.producto_id JOIN bodegas b ON b.id = e.bodega_id";
    public static final String SQL_INVENTARIO_ALMACEN = SELECT_INVENTARIO + " WHERE e.bodega_id = ? ORDER BY p.nombre, p.id";
    public static final String SQL_INVENTARIO_TODOS = SELECT_INVENTARIO + " ORDER BY p.nombre, p.id, b.id";

    static final MapeadorFila<Inventario> MAPEADOR = rs -> new Inventario(
            ProductoDAO.MAPEADOR.mapear(rs),
            new Almacen(rs.getInt("almacen_id"), rs.getString("almacen_nombre")),
            rs.getInt("cantidad"));

    private final BaseDatos bd;

    public InventarioDAO(BaseDatos bd) {
        this.bd = bd;
    }

    // ------------------------------------------------------------------
    // Consultas
    // ------------------------------------------------------------------

    /** Existencia del producto en el almacén; 0 si nunca se ha registrado ahí. */
    public int consultarExistencia(int productoId, int almacenId) {
        return bd.consultarUno(SQL_EXISTENCIA, rs -> rs.getInt("cantidad"), productoId, almacenId).orElse(0);
    }

    public int consultarExistencia(Connection c, int productoId, int almacenId) {
        return bd.consultar(c, SQL_EXISTENCIA, rs -> rs.getInt("cantidad"), productoId, almacenId)
                .stream().findFirst().orElse(0);
    }

    /** Todo el inventario registrado en un almacén. */
    public List<Inventario> inventarioDeAlmacen(int almacenId) {
        return bd.consultar(SQL_INVENTARIO_ALMACEN, MAPEADOR, almacenId);
    }

    /** Todas las existencias de todos los almacenes (para la vista consolidada). */
    public List<Inventario> inventarioDeTodosLosAlmacenes() {
        return bd.consultar(SQL_INVENTARIO_TODOS, MAPEADOR);
    }

    // ------------------------------------------------------------------
    // Movimientos
    // ------------------------------------------------------------------

    /** Primera existencia de un producto recién creado (puede ser 0). Se usa en la misma transacción del alta. */
    public void registrarExistenciaInicial(Connection c, int productoId, int almacenId, int cantidad) {
        if (cantidad < 0) {
            throw new IllegalArgumentException("La existencia inicial no puede ser negativa.");
        }
        bd.actualizar(c, SQL_INSERTAR_EXISTENCIA, productoId, almacenId, cantidad);
    }

    /** Suma unidades; crea la fila si el producto no estaba en ese almacén. */
    public void aumentarExistencia(int productoId, int almacenId, int cantidad) {
        validarCantidad(cantidad);
        bd.actualizar(SQL_AUMENTAR, productoId, almacenId, cantidad);
    }

    public void aumentarExistencia(Connection c, int productoId, int almacenId, int cantidad) {
        validarCantidad(cantidad);
        bd.actualizar(c, SQL_AUMENTAR, productoId, almacenId, cantidad);
    }

    /**
     * Resta unidades solo si alcanzan. Devuelve {@code false} (0 filas afectadas) si la existencia es insuficiente
     * o el producto no está registrado en ese almacén; en ese caso no cambia nada.
     */
    public boolean reducirExistencia(int productoId, int almacenId, int cantidad) {
        validarCantidad(cantidad);
        return bd.actualizar(SQL_REDUCIR, cantidad, productoId, almacenId, cantidad) == 1;
    }

    public boolean reducirExistencia(Connection c, int productoId, int almacenId, int cantidad) {
        validarCantidad(cantidad);
        return bd.actualizar(c, SQL_REDUCIR, cantidad, productoId, almacenId, cantidad) == 1;
    }

    private static void validarCantidad(int cantidad) {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor que cero.");
        }
    }
}
