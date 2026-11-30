package com.jaguar.inventario;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.jaguar.modelo.Almacen;
import com.jaguar.modelo.Inventario;
import com.jaguar.modelo.Producto;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tabla de inventario que se envía a la interfaz (Tarea 2.3).
 *
 * <p>Vista consolidada (Administrador Central y CDU): todos los almacenes, una columna por almacén y el total
 * global por producto. Vista de sucursal (Ventas Sociales y Ventas Matemáticas): solo su almacén; los campos
 * {@code totalGlobal} van en {@code null} y {@link JsonInclude} los omite del JSON, de modo que el servidor
 * no envía ni otros almacenes ni el total.</p>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ConsultaInventario(
        List<Almacen> almacenes,
        boolean incluyeTotalGlobal,
        List<Fila> productos,
        List<ExistenciaAlmacen> totalesPorAlmacen,
        Integer totalGlobal) {

    /** Un producto con su existencia en cada almacén visible. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Fila(
            int productoId,
            String codigo,
            String codigoBarras,
            String nombre,
            String tipo,
            String color,
            String talla,
            BigDecimal precioVenta,
            List<ExistenciaAlmacen> existencias,
            Integer totalGlobal) {

        /** Existencia en un almacén (0 si el producto no está registrado ahí). */
        public int existenciaEn(int almacenId) {
            return existencias.stream().filter(e -> e.almacenId() == almacenId)
                    .mapToInt(ExistenciaAlmacen::existencia).findFirst().orElse(0);
        }
    }

    public record ExistenciaAlmacen(int almacenId, int existencia) { }

    /** Todos los almacenes y el total global; incluye productos del catálogo aún sin existencias (en 0). */
    static ConsultaInventario consolidada(List<Almacen> almacenes, List<Producto> catalogo, List<Inventario> registros) {
        Map<Integer, Map<Integer, Integer>> porProducto = new HashMap<>();
        for (Inventario r : registros) {
            porProducto.computeIfAbsent(r.getProducto().getId(), k -> new HashMap<>())
                    .merge(r.getAlmacen().getId(), r.getExistencia(), Integer::sum);
        }
        List<Fila> filas = new ArrayList<>();
        int[] totalesAlmacen = new int[almacenes.size()];
        int total = 0;
        for (Producto p : catalogo) {
            Map<Integer, Integer> existencias = porProducto.getOrDefault(p.getId(), Map.of());
            List<ExistenciaAlmacen> columnas = new ArrayList<>();
            int totalProducto = 0;
            for (int i = 0; i < almacenes.size(); i++) {
                int cantidad = existencias.getOrDefault(almacenes.get(i).getId(), 0);
                columnas.add(new ExistenciaAlmacen(almacenes.get(i).getId(), cantidad));
                totalesAlmacen[i] += cantidad;
                totalProducto += cantidad;
            }
            total += totalProducto;
            filas.add(fila(p, columnas, totalProducto));
        }
        return new ConsultaInventario(List.copyOf(almacenes), true, filas, totales(almacenes, totalesAlmacen), total);
    }

    /** Solo el almacén indicado; descarta cualquier registro de otro almacén y no calcula total global. */
    static ConsultaInventario deUnAlmacen(Almacen almacen, List<Inventario> registros) {
        Map<Integer, Fila> filas = new LinkedHashMap<>();
        int total = 0;
        for (Inventario r : registros) {
            if (r.getAlmacen().getId() != almacen.getId()) {
                continue; // defensa adicional: la consulta SQL ya filtra por almacén
            }
            filas.put(r.getProducto().getId(), fila(r.getProducto(),
                    List.of(new ExistenciaAlmacen(almacen.getId(), r.getExistencia())), null));
            total += r.getExistencia();
        }
        return new ConsultaInventario(List.of(almacen), false, new ArrayList<>(filas.values()),
                List.of(new ExistenciaAlmacen(almacen.getId(), total)), null);
    }

    private static Fila fila(Producto p, List<ExistenciaAlmacen> existencias, Integer totalGlobal) {
        return new Fila(p.getId(), p.getCodigo(), p.getCodigoBarras(), p.getNombre(), p.getTipo(), p.getColor(),
                p.getTalla(), p.getPrecioVenta(), List.copyOf(existencias), totalGlobal);
    }

    private static List<ExistenciaAlmacen> totales(List<Almacen> almacenes, int[] totales) {
        List<ExistenciaAlmacen> lista = new ArrayList<>();
        for (int i = 0; i < almacenes.size(); i++) {
            lista.add(new ExistenciaAlmacen(almacenes.get(i).getId(), totales[i]));
        }
        return lista;
    }
}
