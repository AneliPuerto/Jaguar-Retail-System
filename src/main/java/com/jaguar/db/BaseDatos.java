package com.jaguar.db;

import com.jaguar.seguridad.Contrasenas;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import javax.sql.DataSource;

/**
 * Punto único de acceso a la base de datos (PostgreSQL).
 * Toma las conexiones de un pool ({@link DataSource}), ejecuta consultas/actualizaciones
 * y administra transacciones. Es seguro para uso concurrente desde varios hilos de peticiones web.
 *
 * <p>La configuración de conexión se lee de variables de entorno (ver {@link FabricaDataSource}); nunca
 * va dentro del código ni del repositorio.</p>
 */
public class BaseDatos {

    /** Variable de entorno (o propiedad {@code jaguar.entorno}) con el entorno: desarrollo, pruebas, produccion. */
    public static final String VARIABLE_ENTORNO = "JAGUAR_ENTORNO";
    public static final String PROPIEDAD_ENTORNO = "jaguar.entorno";

    /** Si está definida, sustituye las contraseñas de los 4 usuarios de ejemplo al cargar el seed (mín. 12 caracteres). */
    public static final String VARIABLE_CLAVE_SEED = "JAGUAR_SEED_PASSWORD";
    public static final String PROPIEDAD_CLAVE_SEED = "jaguar.seed.password";
    private static final int LARGO_MINIMO_CLAVE_SEED = 12;
    private static final String[] USUARIOS_SEED = {"admin", "ventas_cdu", "ventas_sociales", "ventas_matematicas"};

    private static BaseDatos instancia;

    private final DataSource dataSource;

    /** Constructor público para inyección de dependencias y pruebas. */
    public BaseDatos(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource");
    }

    /** Instancia compartida de la aplicación; crea el pool la primera vez usando variables de entorno. */
    public static synchronized BaseDatos getInstancia() {
        if (instancia == null) {
            instancia = new BaseDatos(FabricaDataSource.desdeEntorno());
        }
        return instancia;
    }

    /** Cierra el pool de la instancia compartida (llamar al apagar el servidor). */
    public static synchronized void cerrarInstancia() {
        if (instancia != null) {
            instancia.cerrar();
            instancia = null;
        }
    }

    /** Cierra el pool de conexiones si el DataSource lo permite. */
    public void cerrar() {
        if (dataSource instanceof AutoCloseable) {
            try {
                ((AutoCloseable) dataSource).close();
            } catch (Exception e) {
                throw new BaseDatosException("No se pudo cerrar el pool de conexiones", e);
            }
        }
    }

    // ------------------------------------------------------------------
    // Conexión
    // ------------------------------------------------------------------

    /** Toma una conexión del pool. El llamador debe cerrarla (close la devuelve al pool). */
    public Connection abrirConexion() {
        try {
            return dataSource.getConnection();
        } catch (SQLException e) {
            throw new BaseDatosException("No se pudo obtener una conexión a la base de datos", e);
        }
    }

    // ------------------------------------------------------------------
    // Consultas
    // ------------------------------------------------------------------

    /** Ejecuta un SELECT en su propia conexión. */
    public <T> List<T> consultar(String sql, MapeadorFila<T> mapeador, Object... params) {
        try (Connection c = abrirConexion()) {
            return consultar(c, sql, mapeador, params);
        } catch (SQLException e) {
            throw new BaseDatosException("Error al cerrar la conexión", e);
        }
    }

    /** Ejecuta un SELECT sobre una conexión existente (p. ej. dentro de una transacción). */
    public <T> List<T> consultar(Connection c, String sql, MapeadorFila<T> mapeador, Object... params) {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            asignarParametros(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                List<T> resultado = new ArrayList<>();
                while (rs.next()) {
                    resultado.add(mapeador.mapear(rs));
                }
                return resultado;
            }
        } catch (SQLException e) {
            throw new BaseDatosException("Error en consulta: " + sql, e);
        }
    }

    /** Devuelve la primera fila o vacío si no hay resultados. */
    public <T> Optional<T> consultarUno(String sql, MapeadorFila<T> mapeador, Object... params) {
        return consultar(sql, mapeador, params).stream().findFirst();
    }

    // ------------------------------------------------------------------
    // Actualizaciones (INSERT / UPDATE / DELETE)
    // ------------------------------------------------------------------

    /** Ejecuta un INSERT/UPDATE/DELETE en su propia conexión. Devuelve las filas afectadas. */
    public int actualizar(String sql, Object... params) {
        try (Connection c = abrirConexion()) {
            return actualizar(c, sql, params);
        } catch (SQLException e) {
            throw new BaseDatosException("Error al cerrar la conexión", e);
        }
    }

    /** Ejecuta un INSERT/UPDATE/DELETE sobre una conexión existente. */
    public int actualizar(Connection c, String sql, Object... params) {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            asignarParametros(ps, params);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new BaseDatosException("Error en actualización: " + sql, e);
        }
    }

    // ------------------------------------------------------------------
    // Transacciones
    // ------------------------------------------------------------------

    /**
     * Ejecuta el trabajo dentro de una transacción: commit si termina bien,
     * rollback si lanza cualquier excepción. La conexión vuelve al pool en modo autocommit.
     */
    public <T> T ejecutarEnTransaccion(TrabajoTransaccional<T> trabajo) {
        try (Connection c = abrirConexion()) {
            try {
                c.setAutoCommit(false);
                T resultado = trabajo.ejecutar(c);
                c.commit();
                return resultado;
            } catch (Exception e) {
                try {
                    c.rollback();
                } catch (SQLException ignorada) {
                    e.addSuppressed(ignorada);
                }
                if (e instanceof BaseDatosException) {
                    throw (BaseDatosException) e;
                }
                throw new BaseDatosException("Transacción revertida", e);
            } finally {
                try {
                    c.setAutoCommit(true); // las conexiones del pool se reutilizan
                } catch (SQLException ignorada) {
                    // si la conexión está rota, el pool la descartará
                }
            }
        } catch (SQLException e) {
            throw new BaseDatosException("Error de conexión en la transacción", e);
        }
    }

    // ------------------------------------------------------------------
    // Scripts SQL (esquema y datos de ejemplo)
    // ------------------------------------------------------------------

    /**
     * Ejecuta un script SQL del classpath (p. ej. {@code "db/schema.sql"}) en una sola transacción.
     * Limitación: no admite {@code ;} dentro de literales de texto, ni bloques {@code $$}, ni triggers.
     * Cuando el proyecto crezca, conviene migrarlo a Flyway.
     */
    public void ejecutarScript(String recursoClasspath) {
        List<String> sentencias = dividirSentencias(leerRecurso(recursoClasspath));
        ejecutarEnTransaccion(c -> {
            for (String sentencia : sentencias) {
                try (Statement st = c.createStatement()) {
                    st.execute(sentencia);
                }
            }
            return null;
        });
    }

    /** Quita los comentarios de línea completa ({@code --}) y separa el script por {@code ;}. */
    public static List<String> dividirSentencias(String script) {
        StringBuilder sinComentarios = new StringBuilder();
        for (String linea : script.split("\\R")) {
            if (!linea.trim().startsWith("--")) {
                sinComentarios.append(linea).append('\n');
            }
        }
        List<String> sentencias = new ArrayList<>();
        for (String parte : sinComentarios.toString().split(";")) {
            if (!parte.isBlank()) {
                sentencias.add(parte.trim());
            }
        }
        return sentencias;
    }

    /** Crea las tablas (schema.sql). Es idempotente. */
    public void crearEsquema() {
        ejecutarScript("db/schema.sql");
    }

    /**
     * Carga los datos de ejemplo (seed.sql). Es idempotente.
     * <ul>
     *   <li>Se niega a ejecutarse en producción porque el seed trae contraseñas conocidas.</li>
     *   <li>Si {@code JAGUAR_SEED_PASSWORD} está definida (mínimo 12 caracteres), reemplaza las contraseñas de los
     *       4 usuarios de ejemplo por esa clave. Úsala siempre que la base sea alcanzable desde internet.</li>
     * </ul>
     */
    public void cargarDatosEjemplo() {
        if ("produccion".equalsIgnoreCase(entorno())) {
            throw new IllegalStateException(
                    "El seed contiene contraseñas conocidas y no puede cargarse con " + VARIABLE_ENTORNO + "=produccion");
        }
        String clave = claveSeed();
        if (clave != null && clave.length() < LARGO_MINIMO_CLAVE_SEED) {
            throw new IllegalStateException(
                    VARIABLE_CLAVE_SEED + " debe tener al menos " + LARGO_MINIMO_CLAVE_SEED + " caracteres");
        }
        ejecutarScript("db/seed.sql");
        if (clave != null) {
            for (String usuario : USUARIOS_SEED) {
                actualizar("UPDATE usuarios SET contrasena = ? WHERE usuario = ?", Contrasenas.hashear(clave), usuario);
            }
        }
    }

    /** Entorno actual: propiedad {@code jaguar.entorno} o variable {@code JAGUAR_ENTORNO}; puede ser null. */
    public static String entorno() {
        String propiedad = System.getProperty(PROPIEDAD_ENTORNO);
        return propiedad != null ? propiedad : System.getenv(VARIABLE_ENTORNO);
    }

    private static String claveSeed() {
        String propiedad = System.getProperty(PROPIEDAD_CLAVE_SEED);
        String clave = propiedad != null ? propiedad : System.getenv(VARIABLE_CLAVE_SEED);
        return clave == null || clave.isEmpty() ? null : clave;
    }

    // ------------------------------------------------------------------
    // Utilidades internas
    // ------------------------------------------------------------------

    private static void asignarParametros(PreparedStatement ps, Object[] params) throws SQLException {
        if (params == null) {
            return;
        }
        for (int i = 0; i < params.length; i++) {
            ps.setObject(i + 1, convertir(params[i]));
        }
    }

    /** Adapta tipos de Java a lo que el driver de PostgreSQL acepta. */
    private static Object convertir(Object valor) {
        if (valor instanceof Enum) {
            return ((Enum<?>) valor).name();
        }
        if (valor instanceof Instant) {
            return OffsetDateTime.ofInstant((Instant) valor, ZoneOffset.UTC);
        }
        if (valor instanceof ZonedDateTime) {
            return ((ZonedDateTime) valor).toOffsetDateTime();
        }
        return valor; // LocalDate, LocalDateTime, OffsetDateTime, BigDecimal, etc. los maneja el driver
    }

    private static String leerRecurso(String ruta) {
        try (InputStream in = BaseDatos.class.getClassLoader().getResourceAsStream(ruta)) {
            if (in == null) {
                throw new BaseDatosException("Recurso no encontrado en el classpath: " + ruta);
            }
            try (BufferedReader lector = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                String linea;
                while ((linea = lector.readLine()) != null) {
                    sb.append(linea).append('\n');
                }
                return sb.toString();
            }
        } catch (IOException e) {
            throw new BaseDatosException("No se pudo leer " + ruta, e);
        }
    }
}
