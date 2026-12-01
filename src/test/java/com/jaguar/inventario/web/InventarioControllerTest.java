package com.jaguar.inventario.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jaguar.db.BaseDatosException;
import com.jaguar.inventario.ConflictoInventarioException;
import com.jaguar.inventario.ConsultaInventario;
import com.jaguar.inventario.DatosInvalidosException;
import com.jaguar.inventario.InventarioBDFalsa;
import com.jaguar.inventario.NuevoProducto;
import com.jaguar.inventario.SolicitudTraspaso;
import com.jaguar.modelo.CDU;
import com.jaguar.modelo.Rol;
import com.jaguar.modelo.UsuarioSucursal;
import com.jaguar.seguridad.AccesoDenegadoException;
import com.jaguar.sesion.Sesion;
import jakarta.servlet.http.HttpSession;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class InventarioControllerTest {

    /** HttpSession simulada: solo responde getAttribute desde un mapa. */
    private static HttpSession sesionHttp(Map<String, Object> atributos) {
        return (HttpSession) Proxy.newProxyInstance(InventarioControllerTest.class.getClassLoader(),
                new Class<?>[]{HttpSession.class}, (proxy, metodo, args) -> {
                    if ("getAttribute".equals(metodo.getName())) {
                        return atributos.get((String) args[0]);
                    }
                    throw new UnsupportedOperationException(metodo.getName());
                });
    }

    private static HttpSession conSesion(Sesion sesion) {
        Map<String, Object> atributos = new HashMap<>();
        atributos.put("JAGUAR_SESION", sesion);
        return sesionHttp(atributos);
    }

    private final InventarioBDFalsa bd = InventarioBDFalsa.conDatosDeEjemplo();
    private final InventarioController controlador = new InventarioController(bd.servicio());
    private final InventarioExceptionHandler manejador = new InventarioExceptionHandler();

    @Test
    void sinSesionResponde401ConUnMensajeParaLaInterfaz() {
        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> controlador.consultar(null, sesionHttp(Map.of())));
        var respuesta = manejador.estado(e);
        assertEquals(401, respuesta.getStatusCode().value());
        assertEquals("Inicia sesión para usar el inventario.", respuesta.getBody().mensaje());
        assertTrue(bd.sentencias.isEmpty());
    }

    @Test
    void usaLaSesionGuardadaPorElLoginParaFiltrarAlmacenes() {
        Sesion sociales = new Sesion(new UsuarioSucursal(3, "Ventas Sociales", "ventas_sociales", Rol.VENTAS_SOCIALES, 2));
        ConsultaInventario consulta = controlador.consultar(null, conSesion(sociales));
        assertEquals(1, consulta.almacenes().size());
        assertEquals("Sociales", consulta.almacenes().get(0).getNombre());
        assertNull(consulta.totalGlobal());
    }

    @Test
    void aceptaElContratoPorAtributosQueTambienUsaElPos() {
        Map<String, Object> atributos = new HashMap<>();
        atributos.put("usuarioId", 2);
        atributos.put("nombre", "Ventas CDU");
        atributos.put("rol", "Ventas CDU");
        atributos.put("bodegaId", 1);
        var perfil = controlador.perfil(sesionHttp(atributos));
        assertTrue(perfil.puedeTraspasar());
        assertEquals("CDU", perfil.almacenNombre());

        atributos.put("rol", "ROL_INVENTADO");
        assertThrows(ResponseStatusException.class, () -> controlador.perfil(sesionHttp(atributos)));
        atributos.put("rol", "VENTAS_CDU");
        atributos.remove("bodegaId");
        assertThrows(ResponseStatusException.class, () -> controlador.perfil(sesionHttp(atributos)));
    }

    @Test
    void elAltaResponde201ConElCodigoDeBarrasGenerado() {
        Sesion cdu = new Sesion(new CDU(2, "Ventas CDU", "ventas_cdu", 1));
        var respuesta = controlador.registrarProducto(new NuevoProducto("GOR-NG", "Gorra Jaguar", "Gorra", "Negro",
                "Única", new BigDecimal("55"), new BigDecimal("110"), "Gorras Peninsular", 1, 10), conSesion(cdu));
        assertEquals(201, respuesta.getStatusCode().value());
        assertEquals(13, respuesta.getBody().producto().getCodigoBarras().length());
    }

    @Test
    void elTraspasoDeOtroRolSeRechazaEnElServidor() {
        Sesion sociales = new Sesion(new UsuarioSucursal(3, "Ventas Sociales", "ventas_sociales", Rol.VENTAS_SOCIALES, 2));
        AccesoDenegadoException e = assertThrows(AccesoDenegadoException.class,
                () -> controlador.traspasar(new SolicitudTraspaso(1, 3, 1), conSesion(sociales)));
        assertEquals(403, manejador.accesoDenegado(e).getStatusCode().value());
        assertEquals(Integer.valueOf(15), bd.existencia(1, 2));
    }

    @Test
    void elManejadorTraduceCadaErrorASuCodigoHttpConMensaje() {
        assertEquals(400, manejador.datosInvalidos(new DatosInvalidosException("x")).getStatusCode().value());
        var conflicto = manejador.conflicto(new ConflictoInventarioException("Existencia insuficiente"));
        assertEquals(409, conflicto.getStatusCode().value());
        assertEquals("Existencia insuficiente", conflicto.getBody().mensaje());

        var base = manejador.baseDatos(new BaseDatosException("detalle interno secreto"));
        assertEquals(503, base.getStatusCode().value());
        assertEquals(InventarioExceptionHandler.ERROR_BASE_DATOS, base.getBody().mensaje());
        assertFalse(base.getBody().mensaje().contains("secreto"));
    }
}
