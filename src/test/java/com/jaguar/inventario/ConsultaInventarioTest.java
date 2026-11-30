package com.jaguar.inventario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jaguar.modelo.Almacen;
import com.jaguar.sesion.Sesion;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class ConsultaInventarioTest {

    private static List<Integer> ids(List<Almacen> almacenes) {
        return almacenes.stream().map(Almacen::getId).toList();
    }

    private static ConsultaInventario.Fila fila(ConsultaInventario consulta, int productoId) {
        return consulta.productos().stream().filter(f -> f.productoId() == productoId).findFirst().orElseThrow();
    }

    @Test
    void administradorCentralYCduVenTodosLosAlmacenesYElTotalGlobal() {
        for (Sesion sesion : List.of(Sesiones.admin(), Sesiones.cdu())) {
            ConsultaInventario c = InventarioBDFalsa.conDatosDeEjemplo().servicio().consultarInventario(sesion, null);
            assertEquals(List.of(1, 2, 3), ids(c.almacenes()), sesion.getRol().name());
            assertTrue(c.incluyeTotalGlobal());
            assertEquals(4, c.productos().size()); // incluye el producto sin existencias
            ConsultaInventario.Fila playera = fila(c, 1);
            assertEquals(60, playera.existenciaEn(1));
            assertEquals(15, playera.existenciaEn(2));
            assertEquals(10, playera.existenciaEn(3));
            assertEquals(Integer.valueOf(85), playera.totalGlobal());
            assertEquals(Integer.valueOf(0), fila(c, 4).totalGlobal());
            assertEquals(Integer.valueOf(60 + 15 + 10 + 40 + 6 + 8), c.totalGlobal());
            assertEquals(new ConsultaInventario.ExistenciaAlmacen(1, 100), c.totalesPorAlmacen().get(0));
        }
    }

    @Test
    void socialesYMatematicasSoloVenSuAlmacenSinTotalGlobal() {
        ConsultaInventario sociales = InventarioBDFalsa.conDatosDeEjemplo().servicio()
                .consultarInventario(Sesiones.sociales(), null);
        assertEquals(List.of(2), ids(sociales.almacenes()));
        assertFalse(sociales.incluyeTotalGlobal());
        assertNull(sociales.totalGlobal());
        assertEquals(List.of(1, 2), sociales.productos().stream().map(ConsultaInventario.Fila::productoId).sorted().toList());
        for (ConsultaInventario.Fila f : sociales.productos()) {
            assertNull(f.totalGlobal());
            assertEquals(1, f.existencias().size());
            assertEquals(2, f.existencias().get(0).almacenId());
        }
        assertEquals(15, fila(sociales, 1).existenciaEn(2));
        assertEquals(List.of(new ConsultaInventario.ExistenciaAlmacen(2, 21)), sociales.totalesPorAlmacen());

        ConsultaInventario mate = InventarioBDFalsa.conDatosDeEjemplo().servicio()
                .consultarInventario(Sesiones.matematicas(), null);
        assertEquals(List.of(3), ids(mate.almacenes()));
        assertEquals(List.of(1, 3), mate.productos().stream().map(ConsultaInventario.Fila::productoId).sorted().toList());
        assertNull(mate.totalGlobal());
    }

    @Test
    void elJsonDeUnaSucursalNoLlevaOtrosAlmacenesNiTotalGlobal() {
        JsonMapper json = JsonMapper.builder().build();
        String sociales = json.writeValueAsString(InventarioBDFalsa.conDatosDeEjemplo().servicio()
                .consultarInventario(Sesiones.sociales(), null));
        assertFalse(sociales.contains("totalGlobal"), sociales);
        assertFalse(sociales.contains("\"almacenId\":1"), sociales);
        assertFalse(sociales.contains("\"almacenId\":3"), sociales);
        assertFalse(sociales.contains("CDU") || sociales.contains("Matemáticas"), sociales);
        assertTrue(sociales.contains("\"incluyeTotalGlobal\":false"));

        String cdu = json.writeValueAsString(InventarioBDFalsa.conDatosDeEjemplo().servicio()
                .consultarInventario(Sesiones.cdu(), null));
        assertTrue(cdu.contains("\"totalGlobal\":139"), cdu);
        assertTrue(cdu.contains("Matemáticas"));
    }

    @Test
    void buscaPorCodigoDeBarrasExactoOPorNombre() {
        ServicioInventario servicio = InventarioBDFalsa.conDatosDeEjemplo().servicio();
        ConsultaInventario porCodigo = servicio.consultarInventario(Sesiones.cdu(), "7501000000028");
        assertEquals(List.of(2), porCodigo.productos().stream().map(ConsultaInventario.Fila::productoId).toList());
        assertEquals(Integer.valueOf(46), porCodigo.totalGlobal());

        ConsultaInventario porNombre = servicio.consultarInventario(Sesiones.admin(), "  sudadera ");
        assertEquals(List.of(2, 3), porNombre.productos().stream().map(ConsultaInventario.Fila::productoId).toList());

        // La sucursal busca solo dentro de su almacén: la sudadera gris no está en Sociales.
        ConsultaInventario sociales = servicio.consultarInventario(Sesiones.sociales(), "sudadera");
        assertEquals(List.of(2), sociales.productos().stream().map(ConsultaInventario.Fila::productoId).toList());

        assertTrue(servicio.consultarInventario(Sesiones.cdu(), "100%").productos().isEmpty());
    }

    @Test
    void losAlmacenesVisiblesDependenDelRol() {
        ServicioInventario servicio = InventarioBDFalsa.conDatosDeEjemplo().servicio();
        assertEquals(List.of(1, 2, 3), ids(servicio.almacenesVisibles(Sesiones.admin())));
        assertEquals(List.of(1, 2, 3), ids(servicio.almacenesVisibles(Sesiones.cdu())));
        assertEquals(List.of(2), ids(servicio.almacenesVisibles(Sesiones.sociales())));
        assertEquals(List.of(3), ids(servicio.almacenesVisibles(Sesiones.matematicas())));
    }
}
