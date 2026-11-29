package com.jaguar.seguridad;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jaguar.modelo.Rol;
import java.util.List;
import org.junit.jupiter.api.Test;

class PermisosTest {

    @Test
    void administradorCentralConsultaInventarioGlobalYAdministraCuentas() {
        for (Accion accion : List.of(Accion.CONSULTAR_INVENTARIO_GLOBAL, Accion.CONSULTAR_CUENTAS,
                Accion.LIQUIDAR_CUENTA)) {
            assertTrue(Permisos.puede(Rol.ADMINISTRADOR_CENTRAL, accion), accion.name());
        }
        for (Accion accion : List.of(Accion.GESTIONAR_INVENTARIO, Accion.CONSULTAR_INVENTARIO_PROPIO,
                Accion.TRASPASAR_MERCANCIA, Accion.USAR_POS)) {
            assertFalse(Permisos.puede(Rol.ADMINISTRADOR_CENTRAL, accion), accion.name());
        }
    }

    @Test
    void ventasCduAdministraElAlmacenCentralPeroNoVeInventarioGlobal() {
        for (Accion accion : List.of(Accion.GESTIONAR_INVENTARIO, Accion.CONSULTAR_INVENTARIO_PROPIO,
                Accion.TRASPASAR_MERCANCIA, Accion.USAR_POS)) {
            assertTrue(Permisos.puede(Rol.VENTAS_CDU, accion), accion.name());
        }
        for (Accion accion : List.of(Accion.CONSULTAR_INVENTARIO_GLOBAL, Accion.CONSULTAR_CUENTAS,
                Accion.LIQUIDAR_CUENTA)) {
            assertFalse(Permisos.puede(Rol.VENTAS_CDU, accion), accion.name());
        }
    }

    @Test
    void socialesYMatematicasSoloTienenPosEInventarioPropio() {
        for (Rol rol : List.of(Rol.VENTAS_SOCIALES, Rol.VENTAS_MATEMATICAS)) {
            assertTrue(Permisos.puede(rol, Accion.USAR_POS));
            assertTrue(Permisos.puede(rol, Accion.CONSULTAR_INVENTARIO_PROPIO));
            for (Accion accion : List.of(Accion.GESTIONAR_INVENTARIO, Accion.CONSULTAR_INVENTARIO_GLOBAL,
                    Accion.TRASPASAR_MERCANCIA, Accion.CONSULTAR_CUENTAS, Accion.LIQUIDAR_CUENTA)) {
                assertFalse(Permisos.puede(rol, accion), rol + " no debe poder " + accion);
            }
        }
    }

    @Test
    void rolOAccionNulosNoDanPermiso() {
        assertFalse(Permisos.puede((Rol) null, Accion.USAR_POS));
        assertFalse(Permisos.puede(Rol.ADMINISTRADOR_CENTRAL, null));
    }

    @Test
    void cadaQuienSoloVeSuBodegaSalvoPermisoGlobal() {
        assertTrue(Permisos.puedeConsultarBodega(Rol.VENTAS_SOCIALES, 2, 2));
        assertFalse(Permisos.puedeConsultarBodega(Rol.VENTAS_SOCIALES, 2, 3));
        assertTrue(Permisos.puedeConsultarBodega(Rol.VENTAS_CDU, 1, 1));
        assertFalse(Permisos.puedeConsultarBodega(Rol.VENTAS_CDU, 1, 3));
        assertTrue(Permisos.puedeConsultarBodega(Rol.ADMINISTRADOR_CENTRAL, null, 2));
    }

    @Test
    void exigirLanzaAccesoDenegadoSoloCuandoNoHayPermiso() {
        Permisos.exigir(Rol.ADMINISTRADOR_CENTRAL, Accion.LIQUIDAR_CUENTA);
        assertThrows(AccesoDenegadoException.class, () -> Permisos.exigir(Rol.VENTAS_CDU, Accion.LIQUIDAR_CUENTA));
        assertThrows(AccesoDenegadoException.class, () -> Permisos.exigir(null, Accion.USAR_POS));
        Permisos.exigirConsultaBodega(Rol.VENTAS_MATEMATICAS, 3, 3);
        assertThrows(AccesoDenegadoException.class, () -> Permisos.exigirConsultaBodega(Rol.VENTAS_MATEMATICAS, 3, 2));
    }
}
