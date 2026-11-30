package com.jaguar.inventario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jaguar.dao.InventarioDAO;
import com.jaguar.dao.ProductoDAO;
import com.jaguar.db.BaseDatos;
import com.jaguar.db.BaseDatosException;
import com.jaguar.db.FabricaDataSource;
import com.jaguar.modelo.Producto;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/**
 * Inventario contra un PostgreSQL real (mismas condiciones que BaseDatosIntegracionTest: se omite sin JAGUAR_DB_URL).
 * Solo usa productos que crea la propia prueba y los borra al terminar, para no alterar los datos del seed.
 */
class InventarioIntegracionTest {

    @Test
    void altaConsultaYTraspasoContraPostgreSQL() {
        Assumptions.assumeTrue(System.getenv("JAGUAR_DB_URL") != null, "Sin JAGUAR_DB_URL: prueba omitida");
        Assumptions.assumeTrue(!"produccion".equalsIgnoreCase(BaseDatos.entorno()), "No se corre en producción");
        Assumptions.assumeTrue(System.getenv(BaseDatos.VARIABLE_CLAVE_SEED) == null,
                "Con JAGUAR_SEED_PASSWORD las contraseñas de ejemplo cambian");

        BaseDatos bd = new BaseDatos(FabricaDataSource.desdeEntorno());
        List<Integer> creados = new ArrayList<>();
        try {
            bd.crearEsquema();
            bd.cargarDatosEjemplo();
            ServicioInventario servicio = new ServicioInventario(bd);
            ProductoDAO productos = new ProductoDAO(bd);
            InventarioDAO inventario = new InventarioDAO(bd);
            String sufijo = Long.toString(System.nanoTime(), 36).toUpperCase();

            // 2.2 Alta: producto + existencia inicial, EAN-13 válido y único
            ProductoRegistrado alta = servicio.registrarProducto(Sesiones.cdu(), new NuevoProducto("IT-" + sufijo,
                    "Prueba integración " + sufijo, "Playera", "Verde", "CH", new BigDecimal("80.00"),
                    new BigDecimal("150.00"), "Proveedor de prueba", 1, 30));
            Producto p = alta.producto();
            creados.add(p.getId());
            assertTrue(CodigoBarras.esEan13Valido(p.getCodigoBarras()));
            assertEquals(p.getId(), productos.buscarPorCodigoBarras(p.getCodigoBarras()).orElseThrow().getId());
            assertEquals(30, inventario.consultarExistencia(p.getId(), 1));
            assertTrue(productos.buscarPorNombre("integración " + sufijo.toLowerCase()).stream()
                    .anyMatch(x -> x.getId() == p.getId()));

            // código duplicado: no se guarda
            int antes = bd.consultarUno("SELECT count(*) FROM productos", rs -> rs.getInt(1)).orElseThrow();
            assertThrows(ConflictoInventarioException.class, () -> servicio.registrarProducto(Sesiones.cdu(),
                    new NuevoProducto("IT-" + sufijo, "Otro", "Otro", "Rojo", "M", BigDecimal.ONE, BigDecimal.TEN,
                            "Prov", 1, 1)));
            assertEquals(antes, (int) bd.consultarUno("SELECT count(*) FROM productos", rs -> rs.getInt(1)).orElseThrow());

            // la restricción UNIQUE de la base rechaza un código de barras repetido aunque se salte el servicio
            assertThrows(BaseDatosException.class, () -> bd.actualizar(ProductoDAO.SQL_INSERTAR, 900_000_000,
                    "IT2-" + sufijo, p.getCodigoBarras(), "x", "x", "x", "x", BigDecimal.ONE, BigDecimal.TEN, "x"));

            // 2.4 Traspaso: origen CDU, destino sin fila (se crea) y luego con fila (se suma)
            servicio.traspasar(Sesiones.cdu(), new SolicitudTraspaso(p.getId(), 2, 10));
            servicio.traspasar(Sesiones.cdu(), new SolicitudTraspaso(p.getId(), 2, 5));
            assertEquals(15, inventario.consultarExistencia(p.getId(), 1));
            assertEquals(15, inventario.consultarExistencia(p.getId(), 2));

            // existencia insuficiente: rollback completo
            assertThrows(ConflictoInventarioException.class,
                    () -> servicio.traspasar(Sesiones.cdu(), new SolicitudTraspaso(p.getId(), 3, 16)));
            assertEquals(15, inventario.consultarExistencia(p.getId(), 1));
            assertEquals(0, inventario.consultarExistencia(p.getId(), 3));
            assertTrue(bd.consultarUno(InventarioDAO.SQL_EXISTENCIA, rs -> rs.getInt(1), p.getId(), 3).isEmpty());

            // fallo a mitad de la transacción (FK inexistente en destino): se revierte también el descuento
            assertThrows(BaseDatosException.class, () -> bd.ejecutarEnTransaccion(c -> {
                assertTrue(inventario.reducirExistencia(c, p.getId(), 1, 5));
                inventario.aumentarExistencia(c, p.getId(), 999_999, 5);
                return null;
            }));
            assertEquals(15, inventario.consultarExistencia(p.getId(), 1));

            // 2.3 Consulta por rol
            ConsultaInventario cdu = servicio.consultarInventario(Sesiones.cdu(), p.getCodigoBarras());
            assertEquals(3, cdu.almacenes().size());
            assertEquals(Integer.valueOf(30), cdu.productos().get(0).totalGlobal());
            ConsultaInventario sociales = servicio.consultarInventario(Sesiones.sociales(), null);
            assertEquals(1, sociales.almacenes().size());
            assertNull(sociales.totalGlobal());
            assertTrue(sociales.productos().stream().anyMatch(f -> f.productoId() == p.getId() && f.existenciaEn(2) == 15));
            ConsultaInventario mate = servicio.consultarInventario(Sesiones.matematicas(), null);
            assertFalse(mate.productos().stream().anyMatch(f -> f.productoId() == p.getId()));

            // el POS sigue encontrando el producto por código de barras en su bodega
            int existenciaPos = bd.consultarUno("SELECT COALESCE(e.cantidad, 0) FROM productos p LEFT JOIN existencias e "
                    + "ON e.producto_id = p.id AND e.bodega_id = ? WHERE p.codigo_barras = ?",
                    rs -> rs.getInt(1), 2, p.getCodigoBarras()).orElseThrow();
            assertEquals(15, existenciaPos);
        } finally {
            for (int id : creados) {
                bd.actualizar("DELETE FROM existencias WHERE producto_id = ?", id);
                bd.actualizar("DELETE FROM productos WHERE id = ?", id);
            }
            bd.cerrar();
        }
    }
}
