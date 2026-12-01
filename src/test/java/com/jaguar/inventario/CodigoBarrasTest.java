package com.jaguar.inventario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CodigoBarrasTest {

    @Test
    void calculaElDigitoVerificadorEan13() {
        assertEquals(1, CodigoBarras.digitoVerificador("400638133393")); // 4006381333931, ejemplo GS1 conocido
        assertTrue(CodigoBarras.esEan13Valido("4006381333931"));
        assertTrue(CodigoBarras.esEan13Valido("7501031311309"));
    }

    @Test
    void generaUnEan13InternoConPrefijo20YElConsecutivo() {
        String codigo = CodigoBarras.generarEan13(11);
        assertEquals("2000000000114", codigo);
        assertEquals(13, codigo.length());
        assertTrue(codigo.startsWith(CodigoBarras.PREFIJO_INTERNO));
        assertTrue(CodigoBarras.esEan13Valido(codigo));
    }

    @Test
    void consecutivosDistintosDanCodigosDistintosYValidos() {
        Set<String> codigos = new HashSet<>();
        for (long i = 1; i <= 5_000; i++) {
            String codigo = CodigoBarras.generarEan13(i);
            assertTrue(CodigoBarras.esEan13Valido(codigo), codigo);
            codigos.add(codigo);
        }
        assertEquals(5_000, codigos.size());
        assertTrue(CodigoBarras.esEan13Valido(CodigoBarras.generarEan13(CodigoBarras.CONSECUTIVO_MAXIMO)));
    }

    @Test
    void rechazaConsecutivosFueraDeRango() {
        assertThrows(IllegalArgumentException.class, () -> CodigoBarras.generarEan13(0));
        assertThrows(IllegalArgumentException.class, () -> CodigoBarras.generarEan13(-5));
        assertThrows(IllegalArgumentException.class, () -> CodigoBarras.generarEan13(CodigoBarras.CONSECUTIVO_MAXIMO + 1));
    }

    @Test
    void detectaCodigosInvalidos() {
        assertFalse(CodigoBarras.esEan13Valido("2000000000115")); // dígito verificador incorrecto
        assertFalse(CodigoBarras.esEan13Valido("200000000011"));  // 12 dígitos
        assertFalse(CodigoBarras.esEan13Valido("20000000001A4"));
        assertFalse(CodigoBarras.esEan13Valido(null));
        assertThrows(IllegalArgumentException.class, () -> CodigoBarras.digitoVerificador("123"));
    }
}
