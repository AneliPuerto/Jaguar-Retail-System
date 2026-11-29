package com.jaguar.sesion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jaguar.dao.UsuarioDAO;
import com.jaguar.db.BDFalsa;
import com.jaguar.db.BaseDatos;
import com.jaguar.db.MapeadorFila;
import com.jaguar.modelo.AdmonCentral;
import com.jaguar.modelo.CDU;
import com.jaguar.modelo.Rol;
import com.jaguar.modelo.UsuarioSucursal;
import com.jaguar.seguridad.Contrasenas;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.lang.reflect.Proxy;
import java.sql.ResultSet;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class AutenticacionTest {

    private static final List<String> COLUMNAS = Arrays.asList("id", "nombre", "usuario", "contrasena", "rol", "bodega_id");
    private static final Map<String, Object[]> TABLA = new HashMap<>();

    static {
        TABLA.put("admin", new Object[]{1, "Administrador Central", "admin", Contrasenas.hashear("admin123"), "ADMINISTRADOR_CENTRAL", null});
        TABLA.put("ventas_cdu", new Object[]{2, "Ventas CDU", "ventas_cdu", Contrasenas.hashear("cdu123"), "VENTAS_CDU", 1});
        TABLA.put("ventas_sociales", new Object[]{3, "Ventas Sociales", "ventas_sociales", Contrasenas.hashear("sociales123"), "VENTAS_SOCIALES", 2});
    }

    /** BaseDatos cuyo consultarUno responde desde la tabla en memoria, simulando un ResultSet. */
    private static BaseDatos baseDeUsuarios() {
        return new BaseDatos(new BDFalsa().dataSource()) {
            @Override
            public <T> Optional<T> consultarUno(String sql, MapeadorFila<T> mapeador, Object... params) {
                Object[] fila = TABLA.get((String) params[0]);
                if (fila == null) {
                    return Optional.empty();
                }
                boolean[] ultimoFueNulo = {false};
                ResultSet rs = (ResultSet) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{ResultSet.class},
                        (proxy, metodo, args) -> {
                            switch (metodo.getName()) {
                                case "getInt": {
                                    Object v = fila[COLUMNAS.indexOf((String) args[0])];
                                    ultimoFueNulo[0] = v == null;
                                    return v == null ? 0 : v;
                                }
                                case "getString": return fila[COLUMNAS.indexOf((String) args[0])];
                                case "wasNull": return ultimoFueNulo[0];
                                default: throw new UnsupportedOperationException(metodo.getName());
                            }
                        });
                try {
                    return Optional.ofNullable(mapeador.mapear(rs));
                } catch (java.sql.SQLException e) {
                    throw new IllegalStateException(e);
                }
            }
        };
    }

    private static final UsuarioDAO DAO = new UsuarioDAO(baseDeUsuarios());
    private final ServicioAutenticacion auth = new ServicioAutenticacion(DAO); // una sola instancia para todos

    @Test
    void unLoginInvalidoNoCreaSesion() {
        AlmacenSesion almacen = new AlmacenSesionMemoria();
        assertTrue(auth.iniciarSesion("admin", "incorrecta", almacen).isEmpty());
        assertTrue(auth.iniciarSesion("nadie", "x", almacen).isEmpty());
        assertTrue(auth.iniciarSesion(null, null, almacen).isEmpty());
        assertTrue(auth.obtenerSesion(almacen).isEmpty());
    }

    @Test
    void laSesionGuardaIdNombreRolYBodega() {
        AlmacenSesion almacen = new AlmacenSesionMemoria();
        Sesion s = auth.iniciarSesion("ventas_sociales", "sociales123", almacen).orElseThrow();
        assertEquals(3, s.getIdUsuario());
        assertEquals("Ventas Sociales", s.getNombre());
        assertEquals(Rol.VENTAS_SOCIALES, s.getRol());
        assertEquals(Integer.valueOf(2), s.getBodegaId());
        assertEquals(Rol.VENTAS_SOCIALES, auth.obtenerSesion(almacen).orElseThrow().getRol());
    }

    @Test
    void cadaNavegadorTieneSuPropiaSesionConUnSoloServicio() {
        AlmacenSesion a = new AlmacenSesionMemoria();
        AlmacenSesion b = new AlmacenSesionMemoria();
        auth.iniciarSesion("ventas_sociales", "sociales123", a);
        Sesion sb = auth.iniciarSesion("admin", "admin123", b).orElseThrow();
        assertNull(sb.getBodegaId());
        assertEquals(Rol.VENTAS_SOCIALES, auth.obtenerSesion(a).orElseThrow().getRol()); // A no se pisó
        assertEquals(Rol.ADMINISTRADOR_CENTRAL, auth.obtenerSesion(b).orElseThrow().getRol());
    }

    @Test
    void unLoginFallidoNoCierraLaSesionPrevia() {
        AlmacenSesion almacen = new AlmacenSesionMemoria();
        auth.iniciarSesion("admin", "admin123", almacen);
        assertTrue(auth.iniciarSesion("admin", "mala", almacen).isEmpty());
        assertTrue(auth.obtenerSesion(almacen).isPresent());
    }

    @Test
    void cerrarSesionSoloAfectaAEseAlmacen() {
        AlmacenSesion a = new AlmacenSesionMemoria();
        AlmacenSesion b = new AlmacenSesionMemoria();
        auth.iniciarSesion("admin", "admin123", a);
        auth.iniciarSesion("ventas_cdu", "cdu123", b);
        auth.cerrarSesion(a);
        assertTrue(auth.obtenerSesion(a).isEmpty());
        assertTrue(auth.obtenerSesion(b).isPresent());
    }

    @Test
    void elDaoDevuelveElTipoDeUsuarioCorrecto() {
        assertTrue(DAO.autenticar("admin", "admin123").orElseThrow() instanceof AdmonCentral);
        assertTrue(DAO.autenticar("ventas_cdu", "cdu123").orElseThrow() instanceof CDU);
        assertTrue(DAO.autenticar("ventas_sociales", "sociales123").orElseThrow() instanceof UsuarioSucursal);
    }

    @Test
    void laSesionSeSerializaParaGuardarlaEnLaSesionHttp() throws Exception {
        Sesion original = new Sesion(DAO.autenticar("ventas_sociales", "sociales123").orElseThrow());
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(original);
        }
        Sesion copia;
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            copia = (Sesion) in.readObject();
        }
        assertEquals(3, copia.getIdUsuario());
        assertEquals(Rol.VENTAS_SOCIALES, copia.getRol());
        assertEquals(Integer.valueOf(2), copia.getBodegaId());
    }
}
