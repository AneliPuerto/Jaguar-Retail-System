package com.jaguar.seguridad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class ContrasenasTest {

    @Test
    void elHashUsa600000IteracionesYNoEsTextoPlano() {
        String hash = Contrasenas.hashear("secreto");
        assertTrue(hash.startsWith("pbkdf2_sha256$600000$"));
        assertFalse(hash.contains("secreto"));
    }

    @Test
    void verificaLaContrasenaCorrectaYRechazaLaIncorrecta() {
        String hash = Contrasenas.hashear("secreto");
        assertTrue(Contrasenas.verificar("secreto", hash));
        assertFalse(Contrasenas.verificar("otra", hash));
    }

    @Test
    void cadaHashLlevaUnaSalDistinta() {
        assertFalse(Contrasenas.hashear("secreto").equals(Contrasenas.hashear("secreto")));
    }

    @Test
    void unHashAnteriorDe120000IteracionesSigueValidando() {
        String antiguo = "pbkdf2_sha256$120000$2pgzVwbt9voyAXKR/f9V5Q==$LK1NQKQR26EN8tftckB98GdDUUBJIy+Mz93Na5AAqzk=";
        assertTrue(Contrasenas.verificar("admin123", antiguo));
    }

    @Test
    void lasEntradasInvalidasNoLanzanExcepcion() {
        String hash = Contrasenas.hashear("x");
        assertFalse(Contrasenas.verificar("x", "basura"));
        assertFalse(Contrasenas.verificar("x", null));
        assertFalse(Contrasenas.verificar(null, hash));
        assertFalse(Contrasenas.verificar("x", "pbkdf2_sha256$abc$!!$!!"));
    }

    @Test
    void losHashesDelSeedCorrespondenALasContrasenasDocumentadas() throws IOException {
        String seed;
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("db/seed.sql")) {
            seed = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        Map<String, String> esperadas = Map.of(
                "admin", "admin123", "ventas_cdu", "cdu123",
                "ventas_sociales", "sociales123", "ventas_matematicas", "mate123");
        for (Map.Entry<String, String> e : esperadas.entrySet()) {
            Matcher m = Pattern.compile("'" + e.getKey() + "', '([^']+)'").matcher(seed);
            assertTrue(m.find(), "falta el usuario " + e.getKey());
            assertTrue(Contrasenas.verificar(e.getValue(), m.group(1)), "hash incorrecto para " + e.getKey());
        }
        assertEquals(4, esperadas.size());
    }
}
