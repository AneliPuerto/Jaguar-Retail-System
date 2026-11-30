package com.jaguar.inventario;

import com.jaguar.dao.AlmacenDAO;
import com.jaguar.dao.InventarioDAO;
import com.jaguar.dao.ProductoDAO;
import com.jaguar.db.BaseDatos;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import javax.sql.DataSource;

/**
 * Base de datos simulada en memoria para las pruebas de inventario, al estilo de {@code BDFalsa}: no se conecta a
 * nada, registra lo que se le pide y responde las sentencias de ProductoDAO, AlmacenDAO e InventarioDAO.
 *
 * <p>Simula lo que importa para estas pruebas: transacciones (rollback restaura el estado previo; la secuencia de
 * ids no se revierte, igual que en PostgreSQL), restricciones UNIQUE (SQLState 23505), llaves foráneas (23503) y
 * el descuento condicionado {@code cantidad >= ?}. Con {@link #fallarEn} se fuerza un error a mitad de una
 * transacción.</p>
 */
public class InventarioBDFalsa {

    /** Eventos de conexión: autocommit=false/true, commit, rollback, close. */
    public final List<String> bitacora = new ArrayList<>();
    /** SQL de cada consulta o actualización ejecutada, en orden. */
    public final List<String> sentencias = new ArrayList<>();

    private Map<Integer, String> bodegas = new TreeMap<>();
    private Map<Integer, Map<String, Object>> productos = new TreeMap<>();
    private Map<List<Integer>, Integer> existencias = new LinkedHashMap<>();
    private long secuenciaProductos;
    private final Map<String, SQLException> fallas = new HashMap<>();

    private Map<Integer, String> copiaBodegas;
    private Map<Integer, Map<String, Object>> copiaProductos;
    private Map<List<Integer>, Integer> copiaExistencias;

    /** Las 3 bodegas del seed y 4 productos (el 4 sin existencias en ningún almacén). */
    public static InventarioBDFalsa conDatosDeEjemplo() {
        return new InventarioBDFalsa()
                .almacen(1, "CDU").almacen(2, "Sociales").almacen(3, "Matemáticas")
                .producto(1, "JAG-0001", "7501000000011", "Playera Jaguar", "Playera", "Azul", "M", "85.00", "150.00")
                .producto(2, "JAG-0002", "7501000000028", "Sudadera UADY", "Sudadera", "Azul", "M", "190.00", "320.00")
                .producto(3, "JAG-0003", "7501000000035", "Sudadera UADY", "Sudadera", "Gris", "G", "190.00", "320.00")
                .producto(4, "JAG-0004", "7501000000042", "Termo universitario", "Accesorio", "Plata", "Única", "70.00", "140.00")
                .existencia(1, 1, 60).existencia(1, 2, 15).existencia(1, 3, 10)
                .existencia(2, 1, 40).existencia(2, 2, 6)
                .existencia(3, 3, 8);
    }

    // ------------------------------------------------------------------
    // Preparación y consulta del estado
    // ------------------------------------------------------------------

    public InventarioBDFalsa almacen(int id, String nombre) {
        bodegas.put(id, nombre);
        return this;
    }

    public InventarioBDFalsa producto(int id, String codigo, String codigoBarras, String nombre, String tipo,
                                      String color, String talla, String costo, String precio) {
        Map<String, Object> fila = new LinkedHashMap<>();
        fila.put("id", id);
        fila.put("codigo", codigo);
        fila.put("codigo_barras", codigoBarras);
        fila.put("nombre", nombre);
        fila.put("tipo", tipo);
        fila.put("color", color);
        fila.put("talla", talla);
        fila.put("costo_neto", new BigDecimal(costo));
        fila.put("precio_venta", new BigDecimal(precio));
        fila.put("proveedor", "Proveedor de prueba");
        productos.put(id, fila);
        secuenciaProductos = Math.max(secuenciaProductos, id); // como el setval del seed
        return this;
    }

    public InventarioBDFalsa existencia(int productoId, int almacenId, int cantidad) {
        existencias.put(List.of(productoId, almacenId), cantidad);
        return this;
    }

    /** Último valor entregado por la secuencia de productos (el siguiente nextval devuelve este + 1). */
    public InventarioBDFalsa secuenciaEn(long ultimoValor) {
        secuenciaProductos = ultimoValor;
        return this;
    }

    /** La próxima vez que se ejecute {@code sql}, lanza una SQLException con ese estado y mensaje. */
    public void fallarEn(String sql, String sqlState, String mensaje) {
        fallas.put(sql, new SQLException(mensaje, sqlState));
    }

    /** Existencia guardada, o null si no hay fila para ese producto y almacén. */
    public Integer existencia(int productoId, int almacenId) {
        return existencias.get(List.of(productoId, almacenId));
    }

    public int totalProductos() {
        return productos.size();
    }

    public Map<String, Object> producto(int id) {
        return productos.get(id);
    }

    public boolean huboCommit() {
        return bitacora.contains("commit");
    }

    public boolean huboRollback() {
        return bitacora.contains("rollback");
    }

    public DataSource dataSource() {
        return (DataSource) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{DataSource.class},
                (proxy, metodo, args) -> {
                    if ("getConnection".equals(metodo.getName())) {
                        return conexion();
                    }
                    throw new UnsupportedOperationException(metodo.getName());
                });
    }

    public BaseDatos baseDatos() {
        return new BaseDatos(dataSource());
    }

    public ServicioInventario servicio() {
        return new ServicioInventario(baseDatos());
    }

    // ------------------------------------------------------------------
    // JDBC simulado
    // ------------------------------------------------------------------

    private Connection conexion() {
        return (Connection) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{Connection.class},
                (proxy, metodo, args) -> {
                    switch (metodo.getName()) {
                        case "setAutoCommit":
                            bitacora.add("autocommit=" + args[0]);
                            if (!(Boolean) args[0]) {
                                iniciarTransaccion();
                            }
                            return null;
                        case "commit": bitacora.add("commit"); copiaProductos = null; return null;
                        case "rollback": bitacora.add("rollback"); revertir(); return null;
                        case "close": bitacora.add("close"); return null;
                        case "prepareStatement": return preparada((String) args[0]);
                        default: throw new UnsupportedOperationException(metodo.getName());
                    }
                });
    }

    private void iniciarTransaccion() {
        copiaBodegas = new TreeMap<>(bodegas);
        copiaProductos = new TreeMap<>();
        productos.forEach((id, fila) -> copiaProductos.put(id, new LinkedHashMap<>(fila)));
        copiaExistencias = new LinkedHashMap<>(existencias);
    }

    private void revertir() {
        if (copiaProductos != null) {
            bodegas = copiaBodegas;
            productos = copiaProductos;
            existencias = copiaExistencias;
            copiaProductos = null;
        }
    }

    private PreparedStatement preparada(String sql) {
        List<Object> parametros = new ArrayList<>();
        return (PreparedStatement) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{PreparedStatement.class}, (proxy, metodo, args) -> {
                    switch (metodo.getName()) {
                        case "setObject":
                            int indice = (Integer) args[0];
                            while (parametros.size() < indice) {
                                parametros.add(null);
                            }
                            parametros.set(indice - 1, args[1]);
                            return null;
                        case "executeQuery":
                            registrar(sql);
                            return resultado(consultar(sql, parametros));
                        case "executeUpdate":
                            registrar(sql);
                            return actualizar(sql, parametros);
                        case "close": return null;
                        default: throw new UnsupportedOperationException(metodo.getName());
                    }
                });
    }

    private void registrar(String sql) throws SQLException {
        sentencias.add(sql);
        SQLException falla = fallas.remove(sql);
        if (falla != null) {
            throw falla;
        }
    }

    private List<Map<String, Object>> consultar(String sql, List<Object> p) {
        if (sql.equals(ProductoDAO.SQL_SIGUIENTE_ID)) {
            return List.of(Map.of("nextval", ++secuenciaProductos));
        }
        if (sql.equals(ProductoDAO.SQL_POR_ID)) {
            return productosDonde("id", p.get(0));
        }
        if (sql.equals(ProductoDAO.SQL_POR_CODIGO)) {
            return productosDonde("codigo", p.get(0));
        }
        if (sql.equals(ProductoDAO.SQL_POR_CODIGO_BARRAS)) {
            return productosDonde("codigo_barras", p.get(0));
        }
        if (sql.equals(ProductoDAO.SQL_POR_NOMBRE)) {
            String patron = (String) p.get(0);
            String fragmento = patron.substring(1, patron.length() - 1)
                    .replace("\\%", "%").replace("\\_", "_").replace("\\\\", "\\").toLowerCase(Locale.ROOT);
            return ordenados(productos.values().stream()
                    .filter(f -> ((String) f.get("nombre")).toLowerCase(Locale.ROOT).contains(fragmento)).toList());
        }
        if (sql.equals(ProductoDAO.SQL_LISTAR)) {
            return ordenados(new ArrayList<>(productos.values()));
        }
        if (sql.equals(AlmacenDAO.SQL_LISTAR)) {
            List<Map<String, Object>> filas = new ArrayList<>();
            bodegas.forEach((id, nombre) -> filas.add(filaAlmacen(id, nombre)));
            return filas;
        }
        if (sql.equals(AlmacenDAO.SQL_POR_ID)) {
            int id = entero(p.get(0));
            return bodegas.containsKey(id) ? List.of(filaAlmacen(id, bodegas.get(id))) : List.of();
        }
        if (sql.equals(InventarioDAO.SQL_EXISTENCIA)) {
            Integer cantidad = existencias.get(List.of(entero(p.get(0)), entero(p.get(1))));
            return cantidad == null ? List.of() : List.of(Map.of("cantidad", cantidad));
        }
        if (sql.equals(InventarioDAO.SQL_INVENTARIO_ALMACEN) || sql.equals(InventarioDAO.SQL_INVENTARIO_TODOS)) {
            Integer soloAlmacen = sql.equals(InventarioDAO.SQL_INVENTARIO_ALMACEN) ? entero(p.get(0)) : null;
            List<Map<String, Object>> filas = new ArrayList<>();
            existencias.forEach((llave, cantidad) -> {
                if (soloAlmacen == null || soloAlmacen.equals(llave.get(1))) {
                    Map<String, Object> fila = new LinkedHashMap<>(productos.get(llave.get(0)));
                    fila.put("almacen_id", llave.get(1));
                    fila.put("almacen_nombre", bodegas.get(llave.get(1)));
                    fila.put("cantidad", cantidad);
                    filas.add(fila);
                }
            });
            filas.sort(Comparator.comparing((Map<String, Object> f) -> (String) f.get("nombre"))
                    .thenComparing(f -> (Integer) f.get("id")).thenComparing(f -> (Integer) f.get("almacen_id")));
            return filas;
        }
        throw new UnsupportedOperationException("SQL no simulado: " + sql);
    }

    private int actualizar(String sql, List<Object> p) throws SQLException {
        if (sql.equals(ProductoDAO.SQL_INSERTAR)) {
            int id = entero(p.get(0));
            for (Map<String, Object> f : productos.values()) {
                if (f.get("id").equals(id)) {
                    throw unico("productos_pkey");
                }
                if (f.get("codigo").equals(p.get(1))) {
                    throw unico("productos_codigo_key");
                }
                if (f.get("codigo_barras").equals(p.get(2))) {
                    throw unico("productos_codigo_barras_key");
                }
            }
            String[] columnas = {"id", "codigo", "codigo_barras", "nombre", "tipo", "color", "talla", "costo_neto",
                    "precio_venta", "proveedor"};
            Map<String, Object> fila = new LinkedHashMap<>();
            for (int i = 0; i < columnas.length; i++) {
                fila.put(columnas[i], p.get(i));
            }
            productos.put(id, fila);
            return 1;
        }
        if (sql.equals(InventarioDAO.SQL_INSERTAR_EXISTENCIA) || sql.equals(InventarioDAO.SQL_AUMENTAR)) {
            List<Integer> llave = List.of(entero(p.get(0)), entero(p.get(1)));
            if (!productos.containsKey(llave.get(0)) || !bodegas.containsKey(llave.get(1))) {
                throw new SQLException("insert or update on table \"existencias\" violates foreign key constraint", "23503");
            }
            int cantidad = entero(p.get(2));
            if (existencias.containsKey(llave)) {
                if (sql.equals(InventarioDAO.SQL_INSERTAR_EXISTENCIA)) {
                    throw unico("existencias_pkey");
                }
                existencias.put(llave, existencias.get(llave) + cantidad);
            } else {
                existencias.put(llave, cantidad);
            }
            return 1;
        }
        if (sql.equals(InventarioDAO.SQL_REDUCIR)) {
            int cantidad = entero(p.get(0));
            List<Integer> llave = List.of(entero(p.get(1)), entero(p.get(2)));
            Integer actual = existencias.get(llave);
            if (actual == null || actual < entero(p.get(3))) {
                return 0;
            }
            existencias.put(llave, actual - cantidad);
            return 1;
        }
        throw new UnsupportedOperationException("SQL no simulado: " + sql);
    }

    private List<Map<String, Object>> productosDonde(String columna, Object valor) {
        return productos.values().stream().filter(f -> f.get(columna).equals(valor)).toList();
    }

    private static List<Map<String, Object>> ordenados(List<Map<String, Object>> filas) {
        List<Map<String, Object>> copia = new ArrayList<>(filas);
        copia.sort(Comparator.comparing((Map<String, Object> f) -> (String) f.get("nombre"))
                .thenComparing(f -> (Integer) f.get("id")));
        return copia;
    }

    private static Map<String, Object> filaAlmacen(int id, String nombre) {
        Map<String, Object> fila = new LinkedHashMap<>();
        fila.put("id", id);
        fila.put("nombre", nombre);
        return fila;
    }

    private static SQLException unico(String restriccion) {
        return new SQLException("duplicate key value violates unique constraint \"" + restriccion + "\"", "23505");
    }

    private static int entero(Object valor) {
        return ((Number) valor).intValue();
    }

    private ResultSet resultado(List<Map<String, Object>> filas) {
        int[] actual = {-1};
        Object[] ultimo = {null};
        return (ResultSet) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{ResultSet.class},
                (proxy, metodo, args) -> {
                    switch (metodo.getName()) {
                        case "next": return ++actual[0] < filas.size();
                        case "close": return null;
                        case "wasNull": return ultimo[0] == null;
                        case "getInt": case "getLong": case "getString": case "getBigDecimal": {
                            Map<String, Object> fila = filas.get(actual[0]);
                            Object valor = args[0] instanceof Integer i
                                    ? new ArrayList<>(fila.values()).get(i - 1)
                                    : fila.get((String) args[0]);
                            if (!(args[0] instanceof Integer) && !fila.containsKey((String) args[0])) {
                                throw new SQLException("Columna inexistente: " + args[0]);
                            }
                            ultimo[0] = valor;
                            switch (metodo.getName()) {
                                case "getInt": return valor == null ? 0 : ((Number) valor).intValue();
                                case "getLong": return valor == null ? 0L : ((Number) valor).longValue();
                                case "getBigDecimal": return (BigDecimal) valor;
                                default: return valor == null ? null : valor.toString();
                            }
                        }
                        default: throw new UnsupportedOperationException(metodo.getName());
                    }
                });
    }
}
