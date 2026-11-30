package com.jaguar.inventario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jaguar.dao.InventarioDAO;
import com.jaguar.db.BaseDatosException;
import java.util.List;
import org.junit.jupiter.api.Test;

class TraspasoTest {

    @Test
    void traspasoExitosoDescuentaEnOrigenYSumaEnDestinoEnUnaTransaccion() {
        InventarioBDFalsa bd = InventarioBDFalsa.conDatosDeEjemplo();
        ResultadoTraspaso r = bd.servicio().traspasar(Sesiones.cdu(), new SolicitudTraspaso(1, 2, 5));

        assertEquals(Integer.valueOf(55), bd.existencia(1, 1));
        assertEquals(Integer.valueOf(20), bd.existencia(1, 2));
        assertEquals(Integer.valueOf(10), bd.existencia(1, 3)); // los demás almacenes no cambian
        assertEquals(55, r.existenciaOrigen());
        assertEquals(20, r.existenciaDestino());
        assertEquals("CDU", r.origen().getNombre());
        assertEquals("Sociales", r.destino().getNombre());
        assertEquals("Traspaso realizado: 5 unidades de Playera Jaguar de CDU a Sociales.", r.mensaje());
        assertEquals(List.of("autocommit=false", "commit", "autocommit=true", "close"), bd.bitacora);
        // primero el descuento condicionado y después la suma
        assertTrue(bd.sentencias.indexOf(InventarioDAO.SQL_REDUCIR) < bd.sentencias.indexOf(InventarioDAO.SQL_AUMENTAR));
    }

    @Test
    void siElDestinoNoTeniaElProductoSeCreaLaFila() {
        InventarioBDFalsa bd = InventarioBDFalsa.conDatosDeEjemplo();
        assertNull(bd.existencia(2, 3));
        bd.servicio().traspasar(Sesiones.cdu(), new SolicitudTraspaso(2, 3, 40)); // traspasa todo
        assertEquals(Integer.valueOf(0), bd.existencia(2, 1));
        assertEquals(Integer.valueOf(40), bd.existencia(2, 3));
    }

    @Test
    void existenciaInsuficienteRevierteTodoConUnMensajeClaro() {
        InventarioBDFalsa bd = InventarioBDFalsa.conDatosDeEjemplo();
        ConflictoInventarioException e = assertThrows(ConflictoInventarioException.class,
                () -> bd.servicio().traspasar(Sesiones.cdu(), new SolicitudTraspaso(1, 2, 61)));
        assertEquals("Existencia insuficiente de Playera Jaguar en CDU: hay 60 y se pidieron 61. No se realizó el traspaso.",
                e.getMessage());
        assertEquals(Integer.valueOf(60), bd.existencia(1, 1));
        assertEquals(Integer.valueOf(15), bd.existencia(1, 2));
        assertFalse(bd.sentencias.contains(InventarioDAO.SQL_AUMENTAR), "no debe sumar en destino");
        assertEquals(List.of("autocommit=false", "rollback", "autocommit=true", "close"), bd.bitacora);
    }

    @Test
    void unProductoSinExistenciaEnElOrigenNoSeTraspasa() {
        InventarioBDFalsa bd = InventarioBDFalsa.conDatosDeEjemplo();
        ConflictoInventarioException e = assertThrows(ConflictoInventarioException.class,
                () -> bd.servicio().traspasar(Sesiones.cdu(), new SolicitudTraspaso(3, 2, 1)));
        assertTrue(e.getMessage().contains("hay 0 y se pidieron 1"), e.getMessage());
        assertNull(bd.existencia(3, 1));
        assertNull(bd.existencia(3, 2));
    }

    @Test
    void datosInvalidosSeRechazanAntesDeTocarLaBase() {
        InventarioBDFalsa bd = InventarioBDFalsa.conDatosDeEjemplo();
        ServicioInventario servicio = bd.servicio();
        List<SolicitudTraspaso> invalidas = List.of(
                new SolicitudTraspaso(1, 2, 0),
                new SolicitudTraspaso(1, 2, -3),
                new SolicitudTraspaso(1, 2, null),
                new SolicitudTraspaso(1, 1, 5),       // destino igual al origen
                new SolicitudTraspaso(1, null, 5),
                new SolicitudTraspaso(null, 2, 5),
                new SolicitudTraspaso(1, 2, ServicioInventario.CANTIDAD_MAXIMA + 1));
        for (SolicitudTraspaso s : invalidas) {
            assertThrows(DatosInvalidosException.class, () -> servicio.traspasar(Sesiones.cdu(), s), s.toString());
        }
        DatosInvalidosException mismo = assertThrows(DatosInvalidosException.class,
                () -> servicio.traspasar(Sesiones.cdu(), new SolicitudTraspaso(1, 1, 5)));
        assertEquals("El almacén destino debe ser distinto al de origen.", mismo.getMessage());
        assertThrows(DatosInvalidosException.class, () -> servicio.traspasar(Sesiones.cdu(), null));
        assertTrue(bd.sentencias.isEmpty(), "no debe tocar la base");
        assertTrue(bd.bitacora.isEmpty());
    }

    @Test
    void unDestinoOProductoInexistenteNoCambiaNada() {
        InventarioBDFalsa bd = InventarioBDFalsa.conDatosDeEjemplo();
        DatosInvalidosException destino = assertThrows(DatosInvalidosException.class,
                () -> bd.servicio().traspasar(Sesiones.cdu(), new SolicitudTraspaso(1, 99, 5)));
        assertEquals("El almacén destino no existe.", destino.getMessage());
        DatosInvalidosException producto = assertThrows(DatosInvalidosException.class,
                () -> bd.servicio().traspasar(Sesiones.cdu(), new SolicitudTraspaso(999, 2, 5)));
        assertEquals("El producto seleccionado no existe.", producto.getMessage());
        assertEquals(Integer.valueOf(60), bd.existencia(1, 1));
        assertFalse(bd.huboCommit());
        assertFalse(bd.sentencias.contains(InventarioDAO.SQL_REDUCIR));
    }

    @Test
    void siFallaLaSumaEnDestinoSeRevierteElDescuentoEnOrigen() {
        InventarioBDFalsa bd = InventarioBDFalsa.conDatosDeEjemplo();
        bd.fallarEn(InventarioDAO.SQL_AUMENTAR, "40P01", "deadlock detected");
        assertThrows(BaseDatosException.class,
                () -> bd.servicio().traspasar(Sesiones.cdu(), new SolicitudTraspaso(1, 2, 5)));
        assertTrue(bd.sentencias.contains(InventarioDAO.SQL_REDUCIR), "el descuento sí se ejecutó");
        assertEquals(Integer.valueOf(60), bd.existencia(1, 1), "pero el rollback lo deshizo");
        assertEquals(Integer.valueOf(15), bd.existencia(1, 2));
        assertEquals(List.of("autocommit=false", "rollback", "autocommit=true", "close"), bd.bitacora);
    }

    @Test
    void elModeloInventarioValidaAumentosYReducciones() {
        com.jaguar.modelo.Inventario inv = new com.jaguar.modelo.Inventario(null, null, 10);
        assertEquals(15, inv.aumentar(5).getExistencia());
        assertEquals(0, inv.reducir(10).getExistencia());
        assertThrows(IllegalStateException.class, () -> inv.reducir(11));
        assertThrows(IllegalArgumentException.class, () -> inv.aumentar(0));
        assertThrows(IllegalArgumentException.class, () -> new com.jaguar.modelo.Inventario(null, null, -1));
        assertEquals(10, inv.getExistencia()); // inmutable
    }
}
