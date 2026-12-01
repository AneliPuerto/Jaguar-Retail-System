package com.jaguar.inventario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jaguar.dao.InventarioDAO;
import com.jaguar.dao.ProductoDAO;
import com.jaguar.db.BaseDatos;
import com.jaguar.db.BaseDatosException;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class AltaProductoTest {

    private static NuevoProducto nuevo(String codigo, int almacenId, int existencia) {
        return new NuevoProducto(codigo, "Chamarra Jaguar", "Chamarra", "Negro", "G",
                new BigDecimal("350.00"), new BigDecimal("599.90"), "Textiles del Sureste", almacenId, existencia);
    }

    @Test
    void cduRegistraProductoConEan13YExistenciaInicialEnUnaSolaTransaccion() {
        InventarioBDFalsa bd = InventarioBDFalsa.conDatosDeEjemplo();
        ProductoRegistrado r = bd.servicio().registrarProducto(Sesiones.cdu(), nuevo("CHM-NG-G", 2, 25));

        assertEquals(5, r.producto().getId()); // siguiente valor de la secuencia
        assertEquals(CodigoBarras.generarEan13(5), r.producto().getCodigoBarras());
        assertTrue(CodigoBarras.esEan13Valido(r.producto().getCodigoBarras()));
        assertEquals("Sociales", r.almacen().getNombre());
        assertEquals(25, r.existenciaInicial());
        assertTrue(r.mensaje().contains(r.producto().getCodigoBarras()), r.mensaje());

        // producto y existencia quedaron guardados...
        assertEquals("CHM-NG-G", bd.producto(5).get("codigo"));
        assertEquals(Integer.valueOf(25), bd.existencia(5, 2));
        // ...en una única transacción confirmada
        assertEquals(List.of("autocommit=false", "commit", "autocommit=true", "close"), bd.bitacora);
        assertTrue(bd.sentencias.indexOf(ProductoDAO.SQL_INSERTAR) < bd.sentencias.indexOf(InventarioDAO.SQL_INSERTAR_EXISTENCIA));
    }

    @Test
    void cadaAltaRecibeUnCodigoDeBarrasDistinto() {
        InventarioBDFalsa bd = InventarioBDFalsa.conDatosDeEjemplo();
        ServicioInventario servicio = bd.servicio();
        Set<String> codigos = new HashSet<>();
        for (int i = 1; i <= 5; i++) {
            codigos.add(servicio.registrarProducto(Sesiones.cdu(), nuevo("NUEVO-" + i, 1, 0)).producto().getCodigoBarras());
        }
        assertEquals(5, codigos.size());
        assertEquals(Integer.valueOf(0), bd.existencia(9, 1)); // existencia inicial 0 también crea la fila
    }

    @Test
    void codigoDuplicadoNoGuardaNadaYDevuelveUnErrorClaro() {
        InventarioBDFalsa bd = InventarioBDFalsa.conDatosDeEjemplo();
        ConflictoInventarioException e = assertThrows(ConflictoInventarioException.class,
                () -> bd.servicio().registrarProducto(Sesiones.cdu(), nuevo(" jag-0001 ", 1, 10)));
        assertEquals("Ya existe un producto con el código JAG-0001. No se guardó el producto.", e.getMessage());
        assertEquals(4, bd.totalProductos());
        assertTrue(bd.huboRollback());
        assertFalse(bd.huboCommit());
        assertFalse(bd.sentencias.contains(ProductoDAO.SQL_INSERTAR));
    }

    @Test
    void codigoDeBarrasGeneradoQueYaExisteNoGuardaNada() {
        // Un producto cargado a mano ya tiene el EAN-13 que tocaría al id 5.
        InventarioBDFalsa bd = InventarioBDFalsa.conDatosDeEjemplo()
                .producto(90, "MANUAL-1", CodigoBarras.generarEan13(5), "Cargado a mano", "Otro", "Rojo", "M", "1.00", "2.00")
                .secuenciaEn(4);
        ConflictoInventarioException e = assertThrows(ConflictoInventarioException.class,
                () -> bd.servicio().registrarProducto(Sesiones.cdu(), nuevo("CHM-NG-G", 1, 10)));
        assertTrue(e.getMessage().contains("El código de barras generado (" + CodigoBarras.generarEan13(5) + ") ya existe"),
                e.getMessage());
        assertEquals(5, bd.totalProductos());
        assertNull(bd.existencia(5, 1));
        assertTrue(bd.huboRollback());
    }

    @Test
    void laRestriccionUniqueDeLaBaseSeTraduceAUnErrorClaroSinGuardarNada() {
        // Dos altas simultáneas: la base rechaza la segunda aunque ambas pasaron la validación previa.
        InventarioBDFalsa bd = InventarioBDFalsa.conDatosDeEjemplo();
        bd.fallarEn(ProductoDAO.SQL_INSERTAR, "23505",
                "duplicate key value violates unique constraint \"productos_codigo_barras_key\"");
        ConflictoInventarioException barras = assertThrows(ConflictoInventarioException.class,
                () -> bd.servicio().registrarProducto(Sesiones.cdu(), nuevo("CHM-NG-G", 1, 10)));
        assertTrue(barras.getMessage().startsWith("Ya existe un producto con ese código de barras"), barras.getMessage());

        bd.fallarEn(ProductoDAO.SQL_INSERTAR, "23505",
                "duplicate key value violates unique constraint \"productos_codigo_key\"");
        ConflictoInventarioException codigo = assertThrows(ConflictoInventarioException.class,
                () -> bd.servicio().registrarProducto(Sesiones.cdu(), nuevo("CHM-NG-G", 1, 10)));
        assertEquals("Ya existe un producto con ese código. No se guardó el producto.", codigo.getMessage());

        assertEquals(4, bd.totalProductos());
        assertFalse(bd.huboCommit());
    }

    @Test
    void siFallaLaExistenciaInicialTambienSeRevierteElProducto() {
        InventarioBDFalsa bd = InventarioBDFalsa.conDatosDeEjemplo();
        bd.fallarEn(InventarioDAO.SQL_INSERTAR_EXISTENCIA, "08006", "se perdió la conexión");
        assertThrows(BaseDatosException.class,
                () -> bd.servicio().registrarProducto(Sesiones.cdu(), nuevo("CHM-NG-G", 1, 10)));
        assertTrue(bd.sentencias.contains(ProductoDAO.SQL_INSERTAR), "el INSERT del producto sí se ejecutó");
        assertNull(bd.producto(5), "pero el rollback lo deshizo");
        assertEquals(4, bd.totalProductos());
        assertEquals(List.of("autocommit=false", "rollback", "autocommit=true", "close"), bd.bitacora);
    }

    @Test
    void datosIncompletosOInvalidosSeRechazanSinTocarLaBase() {
        InventarioBDFalsa bd = InventarioBDFalsa.conDatosDeEjemplo();
        ServicioInventario servicio = bd.servicio();
        BigDecimal costo = new BigDecimal("100.00");
        List<NuevoProducto> invalidos = List.of(
                new NuevoProducto(" ", "Gorra", "Gorra", "Negro", "Única", costo, new BigDecimal("150"), "Prov", 1, 1),
                new NuevoProducto("GOR 1", "Gorra", "Gorra", "Negro", "Única", costo, new BigDecimal("150"), "Prov", 1, 1),
                new NuevoProducto("GOR-1", null, "Gorra", "Negro", "Única", costo, new BigDecimal("150"), "Prov", 1, 1),
                new NuevoProducto("GOR-1", "Gorra", "Gorra", "", "Única", costo, new BigDecimal("150"), "Prov", 1, 1),
                new NuevoProducto("GOR-1", "Gorra", "Gorra", "Negro", "Única", null, new BigDecimal("150"), "Prov", 1, 1),
                new NuevoProducto("GOR-1", "Gorra", "Gorra", "Negro", "Única", costo, new BigDecimal("150.555"), "Prov", 1, 1),
                new NuevoProducto("GOR-1", "Gorra", "Gorra", "Negro", "Única", costo, new BigDecimal("-1"), "Prov", 1, 1),
                new NuevoProducto("GOR-1", "Gorra", "Gorra", "Negro", "Única", costo, new BigDecimal("150"), null, 1, 1),
                new NuevoProducto("GOR-1", "Gorra", "Gorra", "Negro", "Única", costo, new BigDecimal("150"), "Prov", null, 1),
                new NuevoProducto("GOR-1", "Gorra", "Gorra", "Negro", "Única", costo, new BigDecimal("150"), "Prov", 1, -1),
                new NuevoProducto("GOR-1", "Gorra", "Gorra", "Negro", "Única", costo, new BigDecimal("150"), "Prov", 1, null));
        for (NuevoProducto datos : invalidos) {
            assertThrows(DatosInvalidosException.class, () -> servicio.registrarProducto(Sesiones.cdu(), datos), datos.toString());
        }
        assertThrows(DatosInvalidosException.class, () -> servicio.registrarProducto(Sesiones.cdu(), null));
        assertTrue(bd.sentencias.isEmpty(), "no debe tocar la base");
        assertTrue(bd.bitacora.isEmpty());
    }

    @Test
    void elPrecioDeVentaDebeSerMayorAlCosto() {
        InventarioBDFalsa bd = InventarioBDFalsa.conDatosDeEjemplo();
        NuevoProducto igual = new NuevoProducto("GOR-1", "Gorra", "Gorra", "Negro", "Única",
                new BigDecimal("100"), new BigDecimal("100.00"), "Prov", 1, 1);
        DatosInvalidosException e = assertThrows(DatosInvalidosException.class,
                () -> bd.servicio().registrarProducto(Sesiones.cdu(), igual));
        assertEquals("El precio de venta debe ser mayor al costo neto del producto.", e.getMessage());
    }

    @Test
    void unAlmacenInexistenteNoGuardaNada() {
        InventarioBDFalsa bd = InventarioBDFalsa.conDatosDeEjemplo();
        DatosInvalidosException e = assertThrows(DatosInvalidosException.class,
                () -> bd.servicio().registrarProducto(Sesiones.cdu(), nuevo("CHM-NG-G", 99, 10)));
        assertEquals("El almacén seleccionado no existe.", e.getMessage());
        assertEquals(4, bd.totalProductos());
        assertFalse(bd.huboCommit());
    }

    @Test
    void normalizaLosDatosAntesDeGuardar() {
        InventarioBDFalsa bd = InventarioBDFalsa.conDatosDeEjemplo();
        NuevoProducto datos = new NuevoProducto("  chm-ng-g ", "  Chamarra   Jaguar ", "Chamarra", "Negro", "G",
                new BigDecimal("350"), new BigDecimal("599.9"), "Textiles", 1, 3);
        ProductoRegistrado r = bd.servicio().registrarProducto(Sesiones.cdu(), datos);
        assertEquals("CHM-NG-G", r.producto().getCodigo());
        assertEquals("Chamarra Jaguar", r.producto().getNombre());
        assertEquals(new BigDecimal("599.90"), bd.producto(5).get("precio_venta"));
        assertNotEquals(r.producto().getCodigo(), r.producto().getCodigoBarras());
    }

    @Test
    void elEsquemaDeclaraUniqueEnCodigoYCodigoDeBarras() throws IOException {
        String esquema = leer("db/schema.sql");
        assertTrue(Pattern.compile("codigo\\s+TEXT NOT NULL UNIQUE").matcher(esquema).find(), "codigo UNIQUE");
        assertTrue(Pattern.compile("codigo_barras\\s+TEXT NOT NULL UNIQUE").matcher(esquema).find(), "codigo_barras UNIQUE");
        // Las bases creadas antes de la tarea 2 reciben la columna y su índice único con la migración idempotente.
        List<String> sentencias = BaseDatos.dividirSentencias(esquema);
        // Ningún comentario en línea con ";" parte una sentencia (dividirSentencias corta por ";").
        for (String s : sentencias) {
            assertTrue(s.matches("(?s)(CREATE|ALTER|UPDATE) .*"), "sentencia cortada: " + s);
        }
        assertTrue(sentencias.contains("ALTER TABLE productos ADD COLUMN IF NOT EXISTS codigo TEXT"));
        assertTrue(sentencias.contains("ALTER TABLE productos ALTER COLUMN codigo SET NOT NULL"));
        assertTrue(sentencias.contains("CREATE UNIQUE INDEX IF NOT EXISTS productos_codigo_key ON productos (codigo)"));
    }

    @Test
    void elSeedTraeCodigosInternosUnicosParaLosDiezProductos() throws IOException {
        Matcher m = Pattern.compile("\\((\\d+),\\s+'(JAG-\\d{4})', '(\\d{13})'").matcher(leer("db/seed.sql"));
        Set<String> codigos = new HashSet<>();
        Set<String> barras = new HashSet<>();
        while (m.find()) {
            assertEquals(String.format("JAG-%04d", Integer.parseInt(m.group(1))), m.group(2));
            codigos.add(m.group(2));
            barras.add(m.group(3));
        }
        assertEquals(10, codigos.size());
        assertEquals(10, barras.size());
    }

    private static String leer(String recurso) throws IOException {
        try (InputStream in = AltaProductoTest.class.getClassLoader().getResourceAsStream(recurso)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
