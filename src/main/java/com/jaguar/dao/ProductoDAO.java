package com.jaguar.dao;

import com.jaguar.db.BaseDatos;
import com.jaguar.db.BaseDatosException;
import com.jaguar.db.MapeadorFila;
import com.jaguar.modelo.Producto;
import java.sql.Connection;
import java.util.List;
import java.util.Optional;

/**
 * Acceso a la tabla {@code productos}. Todo pasa por {@link BaseDatos}; los métodos que reciben una
 * {@link Connection} se usan dentro de una transacción ({@code BaseDatos.ejecutarEnTransaccion}).
 */
public class ProductoDAO {

    static final String COLUMNAS =
            "id, codigo, codigo_barras, nombre, tipo, color, talla, costo_neto, precio_venta, proveedor";

    /** Reserva el siguiente id del producto (la secuencia de la columna identidad); sirve como consecutivo. */
    public static final String SQL_SIGUIENTE_ID = "SELECT nextval(pg_get_serial_sequence('productos', 'id'))";
    public static final String SQL_INSERTAR =
            "INSERT INTO productos (" + COLUMNAS + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
    public static final String SQL_POR_ID = "SELECT " + COLUMNAS + " FROM productos WHERE id = ?";
    public static final String SQL_POR_CODIGO = "SELECT " + COLUMNAS + " FROM productos WHERE codigo = ?";
    public static final String SQL_POR_CODIGO_BARRAS = "SELECT " + COLUMNAS + " FROM productos WHERE codigo_barras = ?";
    public static final String SQL_POR_NOMBRE = "SELECT " + COLUMNAS
            + " FROM productos WHERE LOWER(nombre) LIKE LOWER(?) ESCAPE '\\' ORDER BY nombre, id";
    public static final String SQL_LISTAR = "SELECT " + COLUMNAS + " FROM productos ORDER BY nombre, id";

    /** Convierte una fila con las columnas de {@link #COLUMNAS} (también sirve dentro de un JOIN). */
    public static final MapeadorFila<Producto> MAPEADOR = rs -> new Producto(
            rs.getInt("id"),
            rs.getString("codigo"),
            rs.getString("codigo_barras"),
            rs.getString("nombre"),
            rs.getString("tipo"),
            rs.getString("color"),
            rs.getString("talla"),
            rs.getBigDecimal("costo_neto"),
            rs.getBigDecimal("precio_venta"),
            rs.getString("proveedor"));

    private final BaseDatos bd;

    public ProductoDAO(BaseDatos bd) {
        this.bd = bd;
    }

    /** Toma el siguiente id de la secuencia de productos. No se revierte con rollback (como toda secuencia). */
    public int reservarId(Connection c) {
        long id = bd.consultar(c, SQL_SIGUIENTE_ID, rs -> rs.getLong(1)).stream().findFirst()
                .orElseThrow(() -> new BaseDatosException("La base de datos no devolvió el siguiente id de producto"));
        return Math.toIntExact(id);
    }

    /** Inserta el producto con su id ya reservado. Las restricciones UNIQUE de la tabla rechazan duplicados. */
    public void crear(Connection c, Producto p) {
        bd.actualizar(c, SQL_INSERTAR, p.getId(), p.getCodigo(), p.getCodigoBarras(), p.getNombre(), p.getTipo(),
                p.getColor(), p.getTalla(), p.getCostoNeto(), p.getPrecioVenta(), p.getProveedor());
    }

    /** Variante en su propia conexión (sin existencia inicial). */
    public void crear(Producto p) {
        bd.actualizar(SQL_INSERTAR, p.getId(), p.getCodigo(), p.getCodigoBarras(), p.getNombre(), p.getTipo(),
                p.getColor(), p.getTalla(), p.getCostoNeto(), p.getPrecioVenta(), p.getProveedor());
    }

    public Optional<Producto> buscarPorId(int id) {
        return bd.consultarUno(SQL_POR_ID, MAPEADOR, id);
    }

    public Optional<Producto> buscarPorId(Connection c, int id) {
        return bd.consultar(c, SQL_POR_ID, MAPEADOR, id).stream().findFirst();
    }

    public Optional<Producto> buscarPorCodigo(String codigo) {
        return bd.consultarUno(SQL_POR_CODIGO, MAPEADOR, codigo);
    }

    public Optional<Producto> buscarPorCodigo(Connection c, String codigo) {
        return bd.consultar(c, SQL_POR_CODIGO, MAPEADOR, codigo).stream().findFirst();
    }

    /** Búsqueda exacta, como la del lector de códigos de barras. */
    public Optional<Producto> buscarPorCodigoBarras(String codigoBarras) {
        if (codigoBarras == null || codigoBarras.isBlank()) {
            return Optional.empty();
        }
        return bd.consultarUno(SQL_POR_CODIGO_BARRAS, MAPEADOR, codigoBarras.trim());
    }

    public Optional<Producto> buscarPorCodigoBarras(Connection c, String codigoBarras) {
        return bd.consultar(c, SQL_POR_CODIGO_BARRAS, MAPEADOR, codigoBarras).stream().findFirst();
    }

    /** Productos cuyo nombre contiene el texto (sin distinguir mayúsculas). {@code %} y {@code _} se buscan literalmente. */
    public List<Producto> buscarPorNombre(String fragmento) {
        if (fragmento == null || fragmento.isBlank()) {
            return List.of();
        }
        return bd.consultar(SQL_POR_NOMBRE, MAPEADOR, "%" + escaparLike(fragmento.trim()) + "%");
    }

    /** Catálogo completo ordenado por nombre. */
    public List<Producto> listar() {
        return bd.consultar(SQL_LISTAR, MAPEADOR);
    }

    static String escaparLike(String texto) {
        return texto.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
