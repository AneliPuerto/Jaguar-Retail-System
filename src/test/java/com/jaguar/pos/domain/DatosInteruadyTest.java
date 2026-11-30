package com.jaguar.pos.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class DatosInteruadyTest {

    @Test
    void aceptaLosTresCamposYLosRecorta() {
        var datos = new DatosInteruady("  Facultad de Matemáticas ", " CP Pérez ", " Dra. Ruiz ");
        assertEquals("Facultad de Matemáticas", datos.dependencia());
        assertEquals("CP Pérez", datos.cpResponsable());
        assertEquals("Dra. Ruiz", datos.solicitanteAutoriza());
    }

    @Test
    void cadaCampoEsObligatorio() {
        assertThrows(IllegalArgumentException.class, () -> new DatosInteruady(null, "CP", "Sol"));
        assertThrows(IllegalArgumentException.class, () -> new DatosInteruady("Dep", "  ", "Sol"));
        assertThrows(IllegalArgumentException.class, () -> new DatosInteruady("Dep", "CP", ""));
    }
}
