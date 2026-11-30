package com.jaguar.seguridad;

import com.jaguar.modelo.Rol;
import com.jaguar.modelo.Usuario;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/** Matriz de permisos por rol. Punto único para preguntar "¿este rol puede hacer esta acción?". */
public final class Permisos {

    private static final Map<Rol, Set<Accion>> PERMISOS = new EnumMap<>(Rol.class);

    static {
        // El diagrama le asigna consulta global y administración de cuentas por cobrar.
        PERMISOS.put(Rol.ADMINISTRADOR_CENTRAL, EnumSet.of(
                Accion.CONSULTAR_INVENTARIO_GLOBAL,
                Accion.CONSULTAR_INVENTARIO_CONSOLIDADO,
                Accion.CONSULTAR_CUENTAS,
                Accion.LIQUIDAR_CUENTA));

        // CDU administra el almacén principal, consulta su stock y abastece otras bodegas.
        // Tarea 2: es el único que da de alta productos y, como almacén central, ve la tabla consolidada.
        PERMISOS.put(Rol.VENTAS_CDU, EnumSet.of(
                Accion.GESTIONAR_INVENTARIO,
                Accion.CONSULTAR_INVENTARIO_PROPIO,
                Accion.CONSULTAR_INVENTARIO_CONSOLIDADO,
                Accion.REGISTRAR_PRODUCTO,
                Accion.TRASPASAR_MERCANCIA,
                Accion.USAR_POS));

        // Ventas Sociales y Ventas Matemáticas: POS y consulta de su propio inventario.
        Set<Accion> sucursal = EnumSet.of(Accion.USAR_POS, Accion.CONSULTAR_INVENTARIO_PROPIO);
        PERMISOS.put(Rol.VENTAS_SOCIALES, sucursal);
        PERMISOS.put(Rol.VENTAS_MATEMATICAS, EnumSet.copyOf(sucursal));
    }

    private Permisos() { }

    /** ¿El rol puede realizar la acción? Rol o acción nulos devuelven {@code false}. */
    public static boolean puede(Rol rol, Accion accion) {
        if (rol == null || accion == null) {
            return false;
        }
        return PERMISOS.getOrDefault(rol, EnumSet.noneOf(Accion.class)).contains(accion);
    }

    /** Atajo para un usuario ya cargado. */
    public static boolean puede(Usuario usuario, Accion accion) {
        return usuario != null && puede(usuario.getRol(), accion);
    }

    /**
     * ¿Puede ver el inventario de {@code bodegaConsultada}?
     * Con permiso global sí; con permiso propio, solo si es su bodega asignada.
     */
    public static boolean puedeConsultarBodega(Rol rol, Integer bodegaPropia, int bodegaConsultada) {
        if (puede(rol, Accion.CONSULTAR_INVENTARIO_GLOBAL)) {
            return true;
        }
        return puede(rol, Accion.CONSULTAR_INVENTARIO_PROPIO)
                && bodegaPropia != null && bodegaPropia == bodegaConsultada;
    }

    /**
     * Versión para usar en cada endpoint/servicio del servidor: no hace nada si el rol puede,
     * y lanza {@link AccesoDenegadoException} si no. Ocultar un botón en la pantalla no sustituye esta llamada.
     */
    public static void exigir(Rol rol, Accion accion) {
        if (!puede(rol, accion)) {
            throw new AccesoDenegadoException(rol, accion);
        }
    }

    /** Como {@link #puedeConsultarBodega}, pero lanza {@link AccesoDenegadoException} si no se permite. */
    public static void exigirConsultaBodega(Rol rol, Integer bodegaPropia, int bodegaConsultada) {
        if (!puedeConsultarBodega(rol, bodegaPropia, bodegaConsultada)) {
            throw new AccesoDenegadoException("El rol " + rol + " no puede consultar el inventario de esa bodega");
        }
    }
}
