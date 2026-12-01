package com.jaguar.inventario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jaguar.modelo.Rol;
import com.jaguar.seguridad.AccesoDenegadoException;
import com.jaguar.seguridad.Accion;
import com.jaguar.seguridad.Permisos;
import com.jaguar.sesion.Sesion;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class PermisosInventarioTest {

    private static final NuevoProducto PRODUCTO = new NuevoProducto("GOR-NG", "Gorra Jaguar", "Gorra", "Negro", "Única",
            new BigDecimal("55.00"), new BigDecimal("110.00"), "Gorras Peninsular", 1, 10);
    private static final SolicitudTraspaso TRASPASO = new SolicitudTraspaso(1, 2, 5);

    @Test
    void soloCduDaDeAltaProductosYTraspasaMercancia() {
        assertTrue(Permisos.puede(Rol.VENTAS_CDU, Accion.REGISTRAR_PRODUCTO));
        assertTrue(Permisos.puede(Rol.VENTAS_CDU, Accion.TRASPASAR_MERCANCIA));
        for (Rol rol : List.of(Rol.ADMINISTRADOR_CENTRAL, Rol.VENTAS_SOCIALES, Rol.VENTAS_MATEMATICAS)) {
            assertFalse(Permisos.puede(rol, Accion.REGISTRAR_PRODUCTO), rol.name());
            assertFalse(Permisos.puede(rol, Accion.TRASPASAR_MERCANCIA), rol.name());
        }
    }

    @Test
    void laVistaConsolidadaEsParaAdministradorCentralYCdu() {
        assertTrue(Permisos.puede(Rol.ADMINISTRADOR_CENTRAL, Accion.CONSULTAR_INVENTARIO_CONSOLIDADO));
        assertTrue(Permisos.puede(Rol.VENTAS_CDU, Accion.CONSULTAR_INVENTARIO_CONSOLIDADO));
        assertFalse(Permisos.puede(Rol.VENTAS_SOCIALES, Accion.CONSULTAR_INVENTARIO_CONSOLIDADO));
        assertFalse(Permisos.puede(Rol.VENTAS_MATEMATICAS, Accion.CONSULTAR_INVENTARIO_CONSOLIDADO));
    }

    @Test
    void lasReglasAnterioresQueUsaElPosNoCambian() {
        assertFalse(Permisos.puede(Rol.VENTAS_CDU, Accion.CONSULTAR_INVENTARIO_GLOBAL));
        assertFalse(Permisos.puedeConsultarBodega(Rol.VENTAS_CDU, 1, 3));
        assertFalse(Permisos.puede(Rol.ADMINISTRADOR_CENTRAL, Accion.USAR_POS));
    }

    @Test
    void cduPuedeDarDeAltaYTraspasarEnElServicio() {
        InventarioBDFalsa bd = InventarioBDFalsa.conDatosDeEjemplo();
        bd.servicio().registrarProducto(Sesiones.cdu(), PRODUCTO);
        bd.servicio().traspasar(Sesiones.cdu(), TRASPASO);
        assertEquals(Integer.valueOf(55), bd.existencia(1, 1));
    }

    @Test
    void losDemasRolesNoDanDeAltaNiTocanLaBase() {
        for (Sesion sesion : List.of(Sesiones.admin(), Sesiones.sociales(), Sesiones.matematicas())) {
            InventarioBDFalsa bd = InventarioBDFalsa.conDatosDeEjemplo();
            AccesoDenegadoException e = assertThrows(AccesoDenegadoException.class,
                    () -> bd.servicio().registrarProducto(sesion, PRODUCTO));
            assertEquals("Tu rol (" + sesion.getRol().getEtiqueta() + ") no tiene permiso para dar de alta productos.",
                    e.getMessage());
            assertTrue(bd.sentencias.isEmpty(), sesion.getRol() + " no debe tocar la base");
            assertTrue(bd.bitacora.isEmpty());
            assertEquals(4, bd.totalProductos());
        }
    }

    @Test
    void losDemasRolesNoTraspasanNiTocanLaBase() {
        for (Sesion sesion : List.of(Sesiones.admin(), Sesiones.sociales(), Sesiones.matematicas())) {
            InventarioBDFalsa bd = InventarioBDFalsa.conDatosDeEjemplo();
            AccesoDenegadoException e = assertThrows(AccesoDenegadoException.class,
                    () -> bd.servicio().traspasar(sesion, TRASPASO));
            assertTrue(e.getMessage().endsWith("no tiene permiso para traspasar mercancía."), e.getMessage());
            assertTrue(bd.sentencias.isEmpty(), sesion.getRol() + " no debe tocar la base");
            assertEquals(Integer.valueOf(60), bd.existencia(1, 1));
        }
    }

    @Test
    void sinSesionNoSeOperaElInventario() {
        ServicioInventario servicio = InventarioBDFalsa.conDatosDeEjemplo().servicio();
        assertThrows(AccesoDenegadoException.class, () -> servicio.registrarProducto(null, PRODUCTO));
        assertThrows(AccesoDenegadoException.class, () -> servicio.traspasar(null, TRASPASO));
        assertThrows(AccesoDenegadoException.class, () -> servicio.consultarInventario(null, null));
    }

    @Test
    void elPerfilIndicaQueSeccionesVeCadaRol() {
        ServicioInventario servicio = InventarioBDFalsa.conDatosDeEjemplo().servicio();
        PerfilInventario cdu = servicio.perfil(Sesiones.cdu());
        assertTrue(cdu.puedeRegistrarProducto() && cdu.puedeTraspasar() && cdu.veTodosLosAlmacenes());
        assertEquals("CDU", cdu.almacenNombre());

        PerfilInventario admin = servicio.perfil(Sesiones.admin());
        assertTrue(admin.veTodosLosAlmacenes());
        assertFalse(admin.puedeRegistrarProducto() || admin.puedeTraspasar());

        PerfilInventario sociales = servicio.perfil(Sesiones.sociales());
        assertFalse(sociales.veTodosLosAlmacenes() || sociales.puedeRegistrarProducto() || sociales.puedeTraspasar());
        assertEquals("Sociales", sociales.almacenNombre());
    }
}
