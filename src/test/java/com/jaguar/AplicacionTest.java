package com.jaguar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class AplicacionTest {

    @Test
    void elPuertoPorDefectoEs8080() {
        assertEquals(8080, Aplicacion.leerPuerto(null));
        assertEquals(8080, Aplicacion.leerPuerto("  "));
    }

    @Test
    void leeElPuertoQueInyectaElHosting() {
        assertEquals(10000, Aplicacion.leerPuerto("10000"));
    }

    @Test
    void rechazaPuertosInvalidos() {
        assertThrows(IllegalStateException.class, () -> Aplicacion.leerPuerto("abc"));
        assertThrows(IllegalStateException.class, () -> Aplicacion.leerPuerto("0"));
        assertThrows(IllegalStateException.class, () -> Aplicacion.leerPuerto("70000"));
    }
}
