package com.jaguar.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.jaguar.db.BDFalsa;
import com.jaguar.db.BaseDatos;
import com.jaguar.db.BaseDatosException;
import com.jaguar.db.MapeadorFila;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ServidorSaludTest {

    private static BaseDatos base(boolean responde) {
        return new BaseDatos(new BDFalsa().dataSource()) {
            @Override
            @SuppressWarnings("unchecked")
            public <T> Optional<T> consultarUno(String sql, MapeadorFila<T> mapeador, Object... params) {
                if (!responde) throw new BaseDatosException("la base está dormida: detalle interno secreto");
                return Optional.of((T) Integer.valueOf(1));
            }
        };
    }

    @Test
    void healthResponde200CuandoLaBaseContesta() {
        var respuesta = new ServidorSalud(base(true)).health();
        assertEquals(200, respuesta.getStatusCode().value());
        assertEquals("ok", respuesta.getBody().get("estado"));
    }

    @Test
    void healthResponde503SinFiltrarDetallesCuandoLaBaseFalla() {
        var respuesta = new ServidorSalud(base(false)).health();
        assertEquals(503, respuesta.getStatusCode().value());
        assertEquals("error", respuesta.getBody().get("estado"));
        assertFalse(respuesta.getBody().toString().contains("secreto"));
    }
}
