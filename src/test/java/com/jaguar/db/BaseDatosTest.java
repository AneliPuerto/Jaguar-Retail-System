package com.jaguar.db;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jaguar.seguridad.Contrasenas;
import com.jaguar.modelo.Rol;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class BaseDatosTest {

    @Test
    void transaccionExitosaHaceCommitYDevuelveLaConexionEnAutocommit() {
        BDFalsa falsa = new BDFalsa();
        String resultado = falsa.baseDatos().ejecutarEnTransaccion(c -> "listo");
        assertEquals("listo", resultado);
        assertEquals(List.of("autocommit=false", "commit", "autocommit=true", "close"), falsa.bitacora);
    }

    @Test
    void transaccionConErrorHaceRollbackSinCommit() {
        BDFalsa falsa = new BDFalsa();
        assertThrows(BaseDatosException.class, () ->
                falsa.baseDatos().ejecutarEnTransaccion(c -> { throw new IllegalStateException("falla"); }));
        assertEquals(List.of("autocommit=false", "rollback", "autocommit=true", "close"), falsa.bitacora);
    }

    @Test
    void adaptaLosTiposDeJavaParaPostgreSQL() {
        BDFalsa falsa = new BDFalsa();
        falsa.baseDatos().actualizar("x", Rol.VENTAS_CDU, Instant.parse("2026-11-28T18:00:00Z"),
                LocalDate.of(2026, 1, 2), new BigDecimal("12.50"),
                ZonedDateTime.parse("2026-11-28T12:00:00-06:00[America/Mexico_City]"), null);
        List<Object> p = falsa.parametros;
        assertEquals("VENTAS_CDU", p.get(0));
        assertEquals(OffsetDateTime.parse("2026-11-28T18:00:00Z"), p.get(1));
        assertEquals(LocalDate.of(2026, 1, 2), p.get(2));
        assertEquals(new BigDecimal("12.50"), p.get(3));
        assertTrue(p.get(4) instanceof OffsetDateTime);
        assertNull(p.get(5));
    }

    @Test
    void cerrarCierraElPool() {
        BDFalsa falsa = new BDFalsa();
        falsa.baseDatos().cerrar();
        assertEquals(List.of("pool.close"), falsa.bitacora);
    }

    @Test
    void elSeedSeNiegaEnProduccion() {
        String antes = System.getProperty(BaseDatos.PROPIEDAD_ENTORNO);
        System.setProperty(BaseDatos.PROPIEDAD_ENTORNO, "produccion");
        try {
            BDFalsa falsa = new BDFalsa();
            assertThrows(IllegalStateException.class, () -> falsa.baseDatos().cargarDatosEjemplo());
            assertTrue(falsa.sentencias.isEmpty(), "no debe tocar la base");
        } finally {
            restaurar(BaseDatos.PROPIEDAD_ENTORNO, antes);
        }
    }

    @Test
    void elSeedSinClaveConservaLasContrasenasDeEjemplo() {
        String antesEntorno = System.getProperty(BaseDatos.PROPIEDAD_ENTORNO);
        String antesClave = System.getProperty(BaseDatos.PROPIEDAD_CLAVE_SEED);
        System.setProperty(BaseDatos.PROPIEDAD_ENTORNO, "pruebas");
        System.clearProperty(BaseDatos.PROPIEDAD_CLAVE_SEED);
        try {
            BDFalsa falsa = new BDFalsa();
            falsa.baseDatos().cargarDatosEjemplo();
            assertEquals(7, falsa.sentencias.size());
        } finally {
            restaurar(BaseDatos.PROPIEDAD_ENTORNO, antesEntorno);
            restaurar(BaseDatos.PROPIEDAD_CLAVE_SEED, antesClave);
        }
    }

    @Test
    void elSeedConClaveReemplazaLasContrasenasDeLosCuatroUsuarios() {
        String antesEntorno = System.getProperty(BaseDatos.PROPIEDAD_ENTORNO);
        String antesClave = System.getProperty(BaseDatos.PROPIEDAD_CLAVE_SEED);
        System.setProperty(BaseDatos.PROPIEDAD_ENTORNO, "pruebas");
        System.setProperty(BaseDatos.PROPIEDAD_CLAVE_SEED, "una-clave-larga-123");
        try {
            BDFalsa falsa = new BDFalsa();
            falsa.baseDatos().cargarDatosEjemplo();
            assertEquals(4, falsa.actualizaciones.size());
            // parámetros: (hash, usuario) x 4
            List<String> usuarios = List.of("admin", "ventas_cdu", "ventas_sociales", "ventas_matematicas");
            for (int i = 0; i < 4; i++) {
                String hash = (String) falsa.parametros.get(i * 2);
                assertEquals(usuarios.get(i), falsa.parametros.get(i * 2 + 1));
                assertTrue(Contrasenas.verificar("una-clave-larga-123", hash));
                assertFalse(hash.contains("una-clave-larga-123"));
            }
        } finally {
            restaurar(BaseDatos.PROPIEDAD_ENTORNO, antesEntorno);
            restaurar(BaseDatos.PROPIEDAD_CLAVE_SEED, antesClave);
        }
    }

    @Test
    void unaClaveDeSeedCortaSeRechazaSinTocarLaBase() {
        String antesEntorno = System.getProperty(BaseDatos.PROPIEDAD_ENTORNO);
        String antesClave = System.getProperty(BaseDatos.PROPIEDAD_CLAVE_SEED);
        System.setProperty(BaseDatos.PROPIEDAD_ENTORNO, "pruebas");
        System.setProperty(BaseDatos.PROPIEDAD_CLAVE_SEED, "corta");
        try {
            BDFalsa falsa = new BDFalsa();
            assertThrows(IllegalStateException.class, () -> falsa.baseDatos().cargarDatosEjemplo());
            assertTrue(falsa.sentencias.isEmpty());
        } finally {
            restaurar(BaseDatos.PROPIEDAD_ENTORNO, antesEntorno);
            restaurar(BaseDatos.PROPIEDAD_CLAVE_SEED, antesClave);
        }
    }

    @Test
    void divideElEsquemaYElSeedEnLasSentenciasEsperadas() throws IOException {
        List<String> esquema = BaseDatos.dividirSentencias(leer("db/schema.sql"));
        List<String> seed = BaseDatos.dividirSentencias(leer("db/seed.sql"));
        assertEquals(7, esquema.stream().filter(s -> s.startsWith("CREATE TABLE")).count());
        assertEquals(16, esquema.size()); // 7 tablas + 4 de la migración de la Tarea 2 (código del producto) + 5 índices
        assertEquals(7, seed.size());     // 4 INSERT + 3 setval
    }

    private static String leer(String recurso) throws IOException {
        try (InputStream in = BaseDatosTest.class.getClassLoader().getResourceAsStream(recurso)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static void restaurar(String propiedad, String valor) {
        if (valor == null) {
            System.clearProperty(propiedad);
        } else {
            System.setProperty(propiedad, valor);
        }
    }
}
