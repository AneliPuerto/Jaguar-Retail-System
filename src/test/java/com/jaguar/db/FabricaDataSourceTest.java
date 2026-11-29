package com.jaguar.db;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;

class FabricaDataSourceTest {

    private static Map<String, String> variablesValidas() {
        Map<String, String> v = new HashMap<>();
        v.put("JAGUAR_DB_URL", "jdbc:postgresql://localhost:1/jaguar");
        v.put("JAGUAR_DB_USER", "usuario");
        v.put("JAGUAR_DB_PASSWORD", "SECRETO-123");
        return v;
    }

    @Test
    void creaElPoolConLasVariablesCompletas() throws Exception {
        DataSource ds = FabricaDataSource.desdeVariables(variablesValidas());
        assertNotNull(ds); // no exige que la base responda al arrancar
        ((AutoCloseable) ds).close();
    }

    @Test
    void siFaltaUnaVariableObligatoriaFallaSinMostrarSusValores() {
        for (String falta : new String[]{"JAGUAR_DB_URL", "JAGUAR_DB_USER", "JAGUAR_DB_PASSWORD"}) {
            Map<String, String> v = variablesValidas();
            v.remove(falta);
            IllegalStateException e = assertThrows(IllegalStateException.class, () -> FabricaDataSource.desdeVariables(v));
            assertTrue(e.getMessage().contains(falta));
            assertFalse(e.getMessage().contains("SECRETO-123"));
        }
    }

    @Test
    void rechazaTamanoDePoolInvalido() {
        for (String malo : new String[]{"abc", "0", "-3"}) {
            Map<String, String> v = variablesValidas();
            v.put("JAGUAR_DB_POOL_MAX", malo);
            assertThrows(IllegalStateException.class, () -> FabricaDataSource.desdeVariables(v));
        }
    }

    @Test
    void validaElTimeoutDeConexion() {
        Map<String, String> v = variablesValidas();
        assertEquals(3000, FabricaDataSource.esperaConexion(v));
        v.put("JAGUAR_DB_TIMEOUT_MS", "15000");
        assertEquals(15000, FabricaDataSource.esperaConexion(v));
        v.put("JAGUAR_DB_TIMEOUT_MS", "100");
        assertThrows(IllegalStateException.class, () -> FabricaDataSource.esperaConexion(v));
        v.put("JAGUAR_DB_TIMEOUT_MS", "mucho");
        assertThrows(IllegalStateException.class, () -> FabricaDataSource.esperaConexion(v));
    }
}
