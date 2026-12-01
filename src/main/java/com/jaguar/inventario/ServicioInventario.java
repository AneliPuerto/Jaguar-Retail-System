package com.jaguar.inventario;

import com.jaguar.dao.AlmacenDAO;
import com.jaguar.dao.InventarioDAO;
import com.jaguar.dao.ProductoDAO;
import com.jaguar.db.BaseDatos;
import com.jaguar.db.BaseDatosException;
import com.jaguar.db.TrabajoTransaccional;
import com.jaguar.modelo.Almacen;
import com.jaguar.modelo.Inventario;
import com.jaguar.modelo.Producto;
import com.jaguar.modelo.Rol;
import com.jaguar.seguridad.AccesoDenegadoException;
import com.jaguar.seguridad.Accion;
import com.jaguar.seguridad.Permisos;
import com.jaguar.sesion.Sesion;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Lógica de negocio del inventario (Tarea 2): alta de producto, consulta por almacén y traspasos.
 *
 * <ul>
 *   <li>Cada operación valida el rol en el servidor con {@link Permisos#exigir}; la interfaz solo oculta botones.</li>
 *   <li>Las operaciones de varios pasos corren en una sola transacción ({@link BaseDatos#ejecutarEnTransaccion}):
 *       si algo falla, se revierte todo y se informa con un mensaje claro.</li>
 *   <li>No guarda estado: una instancia atiende a todos los usuarios.</li>
 * </ul>
 */
public class ServicioInventario {

    /** Tope por movimiento, para no desbordar la columna INTEGER con capturas erróneas. */
    public static final int CANTIDAD_MAXIMA = 1_000_000;

    private final BaseDatos bd;
    private final ProductoDAO productos;
    private final AlmacenDAO almacenes;
    private final InventarioDAO inventario;

    public ServicioInventario(BaseDatos bd, ProductoDAO productos, AlmacenDAO almacenes, InventarioDAO inventario) {
        this.bd = bd;
        this.productos = productos;
        this.almacenes = almacenes;
        this.inventario = inventario;
    }

    /** Atajo que crea los DAO sobre la misma {@link BaseDatos}. */
    public ServicioInventario(BaseDatos bd) {
        this(bd, new ProductoDAO(bd), new AlmacenDAO(bd), new InventarioDAO(bd));
    }

    // ------------------------------------------------------------------
    // Perfil y catálogos para la interfaz
    // ------------------------------------------------------------------

    public PerfilInventario perfil(Sesion sesion) {
        Rol rol = rolDe(sesion);
        Integer almacenId = sesion.getBodegaId();
        String almacenNombre = almacenId == null ? null
                : almacenes.buscarPorId(almacenId).map(Almacen::getNombre).orElse(null);
        return new PerfilInventario(sesion.getNombre(), rol.getEtiqueta(), almacenId, almacenNombre,
                Permisos.puede(rol, Accion.CONSULTAR_INVENTARIO_CONSOLIDADO),
                Permisos.puede(rol, Accion.REGISTRAR_PRODUCTO),
                Permisos.puede(rol, Accion.TRASPASAR_MERCANCIA));
    }

    /** Almacenes que la sesión puede ver: todos con vista consolidada; si no, solo el asignado. */
    public List<Almacen> almacenesVisibles(Sesion sesion) {
        Rol rol = rolDe(sesion);
        if (Permisos.puede(rol, Accion.CONSULTAR_INVENTARIO_CONSOLIDADO)) {
            return almacenes.listar();
        }
        return List.of(almacenPropio(sesion, rol));
    }

    // ------------------------------------------------------------------
    // 2.2 Alta de producto (solo CDU)
    // ------------------------------------------------------------------

    /**
     * Registra el producto y su existencia inicial en una misma transacción. El código de barras EAN-13 se genera
     * a partir del id reservado. Si el código o el código de barras ya existen, no se guarda nada.
     */
    public ProductoRegistrado registrarProducto(Sesion sesion, NuevoProducto datos) {
        Rol rol = rolDe(sesion);
        exigir(rol, Accion.REGISTRAR_PRODUCTO, "dar de alta productos");
        if (datos == null) {
            throw new DatosInvalidosException("Captura los datos del producto.");
        }
        NuevoProducto nuevo = datos.validado();

        return enTransaccion(c -> {
            Almacen almacen = almacenes.buscarPorId(c, nuevo.almacenId())
                    .orElseThrow(() -> new DatosInvalidosException("El almacén seleccionado no existe."));
            if (productos.buscarPorCodigo(c, nuevo.codigo()).isPresent()) {
                throw new ConflictoInventarioException(
                        "Ya existe un producto con el código " + nuevo.codigo() + ". No se guardó el producto.");
            }
            int id = productos.reservarId(c);
            String codigoBarras = CodigoBarras.generarEan13(id);
            if (productos.buscarPorCodigoBarras(c, codigoBarras).isPresent()) {
                throw new ConflictoInventarioException("El código de barras generado (" + codigoBarras
                        + ") ya existe. No se guardó el producto; vuelve a intentarlo para generar uno nuevo.");
            }
            Producto producto = new Producto(id, nuevo.codigo(), codigoBarras, nuevo.nombre(), nuevo.tipo(),
                    nuevo.color(), nuevo.talla(), nuevo.costoNeto(), nuevo.precioVenta(), nuevo.proveedor());
            productos.crear(c, producto);
            inventario.registrarExistenciaInicial(c, id, almacen.getId(), nuevo.existenciaInicial());
            String mensaje = "Producto " + producto.getNombre() + " registrado con código de barras " + codigoBarras
                    + " y existencia inicial de " + nuevo.existenciaInicial() + " en " + almacen.getNombre() + ".";
            return new ProductoRegistrado(mensaje, producto, almacen, nuevo.existenciaInicial());
        });
    }

    // ------------------------------------------------------------------
    // 2.3 Consulta de inventario (visibilidad según la sesión)
    // ------------------------------------------------------------------

    /**
     * Administrador Central y CDU: todos los almacenes con total global. Ventas Sociales y Matemáticas: solo su
     * almacén, sin total global. {@code termino} filtra por código de barras exacto o por nombre (opcional).
     */
    public ConsultaInventario consultarInventario(Sesion sesion, String termino) {
        Rol rol = rolDe(sesion);
        boolean filtrar = termino != null && !termino.isBlank();

        if (Permisos.puede(rol, Accion.CONSULTAR_INVENTARIO_CONSOLIDADO)) {
            List<Producto> catalogo = filtrar ? buscarProductos(termino) : productos.listar();
            return ConsultaInventario.consolidada(almacenes.listar(), catalogo,
                    inventario.inventarioDeTodosLosAlmacenes());
        }

        exigir(rol, Accion.CONSULTAR_INVENTARIO_PROPIO, "consultar el inventario");
        Almacen propio = almacenPropio(sesion, rol);
        List<Inventario> registros = inventario.inventarioDeAlmacen(propio.getId());
        if (filtrar) {
            Set<Integer> ids = buscarProductos(termino).stream().map(Producto::getId).collect(Collectors.toSet());
            registros = registros.stream().filter(r -> ids.contains(r.getProducto().getId())).toList();
        }
        return ConsultaInventario.deUnAlmacen(propio, registros);
    }

    /** Coincidencia exacta por código de barras primero y luego por nombre, sin repetidos. */
    List<Producto> buscarProductos(String termino) {
        Map<Integer, Producto> encontrados = new LinkedHashMap<>();
        productos.buscarPorCodigoBarras(termino).ifPresent(p -> encontrados.put(p.getId(), p));
        for (Producto p : productos.buscarPorNombre(termino)) {
            encontrados.putIfAbsent(p.getId(), p);
        }
        return List.copyOf(encontrados.values());
    }

    // ------------------------------------------------------------------
    // 2.4 Traspaso entre almacenes (solo CDU)
    // ------------------------------------------------------------------

    /**
     * Mueve unidades del almacén del CDU (origen) al destino en una sola transacción:
     * 1) descuento condicionado en origen, 2) suma en destino (crea la fila si no existe).
     * Si el descuento no afecta filas o cualquier paso falla, se revierte todo.
     */
    public ResultadoTraspaso traspasar(Sesion sesion, SolicitudTraspaso solicitud) {
        Rol rol = rolDe(sesion);
        exigir(rol, Accion.TRASPASAR_MERCANCIA, "traspasar mercancía");
        Integer origenId = sesion.getBodegaId();
        if (origenId == null) {
            throw new AccesoDenegadoException("Tu usuario no tiene un almacén de origen asignado.");
        }
        validar(solicitud, origenId);
        int productoId = solicitud.productoId();
        int destinoId = solicitud.almacenDestinoId();
        int cantidad = solicitud.cantidad();

        return enTransaccion(c -> {
            Producto producto = productos.buscarPorId(c, productoId)
                    .orElseThrow(() -> new DatosInvalidosException("El producto seleccionado no existe."));
            Almacen origen = almacenes.buscarPorId(c, origenId)
                    .orElseThrow(() -> new DatosInvalidosException("Tu almacén de origen no existe."));
            Almacen destino = almacenes.buscarPorId(c, destinoId)
                    .orElseThrow(() -> new DatosInvalidosException("El almacén destino no existe."));

            // 1. Reducir en origen (UPDATE ... SET cantidad = cantidad - ? WHERE ... AND cantidad >= ?)
            if (!inventario.reducirExistencia(c, productoId, origenId, cantidad)) {
                int disponible = inventario.consultarExistencia(c, productoId, origenId);
                throw new ConflictoInventarioException("Existencia insuficiente de " + producto.getNombre() + " en "
                        + origen.getNombre() + ": hay " + disponible + " y se pidieron " + cantidad
                        + ". No se realizó el traspaso.");
            }
            // 2. Aumentar en destino (crea la fila o suma)
            inventario.aumentarExistencia(c, productoId, destinoId, cantidad);

            int existenciaOrigen = inventario.consultarExistencia(c, productoId, origenId);
            int existenciaDestino = inventario.consultarExistencia(c, productoId, destinoId);
            String mensaje = "Traspaso realizado: " + cantidad + " " + (cantidad == 1 ? "unidad" : "unidades")
                    + " de " + producto.getNombre() + " de " + origen.getNombre() + " a " + destino.getNombre() + ".";
            return new ResultadoTraspaso(mensaje, productoId, producto.getNombre(), producto.getCodigoBarras(),
                    cantidad, origen, existenciaOrigen, destino, existenciaDestino);
        });
    }

    private static void validar(SolicitudTraspaso s, int origenId) {
        if (s == null) {
            throw new DatosInvalidosException("Captura los datos del traspaso.");
        }
        if (s.productoId() == null || s.productoId() <= 0) {
            throw new DatosInvalidosException("Selecciona el producto a traspasar.");
        }
        if (s.almacenDestinoId() == null || s.almacenDestinoId() <= 0) {
            throw new DatosInvalidosException("Selecciona el almacén destino.");
        }
        if (s.cantidad() == null || s.cantidad() <= 0) {
            throw new DatosInvalidosException("La cantidad a traspasar debe ser mayor que cero.");
        }
        if (s.cantidad() > CANTIDAD_MAXIMA) {
            throw new DatosInvalidosException("La cantidad a traspasar no puede superar " + CANTIDAD_MAXIMA + " unidades.");
        }
        if (s.almacenDestinoId() == origenId) {
            throw new DatosInvalidosException("El almacén destino debe ser distinto al de origen.");
        }
    }

    // ------------------------------------------------------------------
    // Utilidades
    // ------------------------------------------------------------------

    private static Rol rolDe(Sesion sesion) {
        if (sesion == null || sesion.getRol() == null) {
            throw new AccesoDenegadoException("Inicia sesión para usar el inventario.");
        }
        return sesion.getRol();
    }

    /** {@link Permisos#exigir} con un mensaje que la interfaz puede mostrar tal cual. */
    private static void exigir(Rol rol, Accion accion, String descripcion) {
        try {
            Permisos.exigir(rol, accion);
        } catch (AccesoDenegadoException e) {
            throw new AccesoDenegadoException("Tu rol (" + rol.getEtiqueta() + ") no tiene permiso para " + descripcion + ".");
        }
    }

    private Almacen almacenPropio(Sesion sesion, Rol rol) {
        Integer propio = sesion.getBodegaId();
        if (propio == null) {
            throw new AccesoDenegadoException("Tu usuario no tiene un almacén asignado.");
        }
        Permisos.exigirConsultaBodega(rol, propio, propio);
        return almacenes.buscarPorId(propio)
                .orElseThrow(() -> new DatosInvalidosException("Tu almacén asignado no existe."));
    }

    /**
     * Ejecuta en una transacción y traduce los errores: las reglas de negocio lanzadas dentro (ya revertidas)
     * se devuelven tal cual, y una violación UNIQUE de la base (dos altas simultáneas) se vuelve un conflicto claro.
     */
    private <T> T enTransaccion(TrabajoTransaccional<T> trabajo) {
        try {
            return bd.ejecutarEnTransaccion(trabajo);
        } catch (BaseDatosException e) {
            Throwable causa = e.getCause();
            if (causa instanceof DatosInvalidosException
                    || causa instanceof ConflictoInventarioException
                    || causa instanceof AccesoDenegadoException) {
                throw (RuntimeException) causa;
            }
            SQLException sql = sqlException(e);
            if (sql != null && "23505".equals(sql.getSQLState())) {
                String detalle = String.valueOf(sql.getMessage());
                if (detalle.contains("codigo_barras")) {
                    throw new ConflictoInventarioException(
                            "Ya existe un producto con ese código de barras. No se guardó el producto; vuelve a intentarlo.");
                }
                if (detalle.contains("productos_codigo_key")) {
                    throw new ConflictoInventarioException("Ya existe un producto con ese código. No se guardó el producto.");
                }
                throw new ConflictoInventarioException("El registro ya existe. No se guardó ningún cambio.");
            }
            throw e;
        }
    }

    private static SQLException sqlException(Throwable t) {
        for (Throwable actual = t; actual != null; actual = actual.getCause()) {
            if (actual instanceof SQLException sql) {
                return sql;
            }
        }
        return null;
    }
}
