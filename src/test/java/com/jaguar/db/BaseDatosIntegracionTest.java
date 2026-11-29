package com.jaguar.db;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jaguar.dao.UsuarioDAO;
import com.jaguar.modelo.Usuario;
import java.util.Optional;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/**
 * Prueba contra un PostgreSQL real. Se omite si no están definidas las variables JAGUAR_DB_*
 * (en GitHub Actions las define el workflow; en local, ver el documento de despliegue).
 */
class BaseDatosIntegracionTest {

    @Test
    void esquemaSeedLoginYTransaccionesContraPostgreSQL() {
        Assumptions.assumeTrue(System.getenv("JAGUAR_DB_URL") != null, "Sin JAGUAR_DB_URL: prueba omitida");
        Assumptions.assumeTrue(!"produccion".equalsIgnoreCase(BaseDatos.entorno()), "No se corre en producción");
        Assumptions.assumeTrue(System.getenv(BaseDatos.VARIABLE_CLAVE_SEED) == null,
                "Con JAGUAR_SEED_PASSWORD las contraseñas de ejemplo cambian");

        BaseDatos bd = BaseDatos.getInstancia();
        try {
            bd.crearEsquema();
            bd.cargarDatosEjemplo();
            bd.crearEsquema();
            bd.cargarDatosEjemplo(); // idempotentes

            // 7 tablas
            int tablas = bd.consultarUno(
                    "SELECT count(*) FROM information_schema.tables WHERE table_schema = 'public' AND table_name IN "
                    + "('bodegas','usuarios','productos','existencias','ventas','detalle_venta','cuentas_por_cobrar')",
                    rs -> rs.getInt(1)).orElse(0);
            assertEquals(7, tablas);

            // datos de ejemplo
            assertEquals(3, (int) bd.consultarUno("SELECT count(*) FROM bodegas", rs -> rs.getInt(1)).get());
            assertEquals(4, (int) bd.consultarUno("SELECT count(*) FROM usuarios", rs -> rs.getInt(1)).get());
            assertEquals(10, (int) bd.consultarUno("SELECT count(*) FROM productos", rs -> rs.getInt(1)).get());

            // login real con el hash guardado
            UsuarioDAO dao = new UsuarioDAO(bd);
            Optional<Usuario> admin = dao.autenticar("admin", "admin123");
            assertTrue(admin.isPresent());
            assertTrue(dao.autenticar("admin", "incorrecta").isEmpty());
            assertTrue(dao.autenticar("nadie", "admin123").isEmpty());

            // la transacción con error revierte
            assertThrows(BaseDatosException.class, () -> bd.ejecutarEnTransaccion(c -> {
                bd.actualizar(c, "INSERT INTO bodegas (nombre) VALUES (?)", "Bodega de prueba");
                throw new IllegalStateException("forzar rollback");
            }));
            assertEquals(0, (int) bd.consultarUno("SELECT count(*) FROM bodegas WHERE nombre = ?",
                    rs -> rs.getInt(1), "Bodega de prueba").get());

            // el descuento condicionado nunca deja el stock negativo
            int filas = bd.actualizar("UPDATE existencias SET cantidad = cantidad - ? "
                    + "WHERE producto_id = 1 AND bodega_id = 1 AND cantidad >= ?", 1_000_000, 1_000_000);
            assertEquals(0, filas);
        } finally {
            BaseDatos.cerrarInstancia();
        }
    }
}