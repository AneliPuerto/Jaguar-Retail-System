package com.jaguar.db;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.util.Map;
import javax.sql.DataSource;

/**
 * Crea el pool de conexiones (HikariCP) a partir de variables de entorno.
 *
 * <ul>
 *   <li>{@code JAGUAR_DB_URL}: p. ej. {@code jdbc:postgresql://localhost:5432/jaguar} (obligatoria)</li>
 *   <li>{@code JAGUAR_DB_USER} (obligatoria)</li>
 *   <li>{@code JAGUAR_DB_PASSWORD} (obligatoria)</li>
 *   <li>{@code JAGUAR_DB_POOL_MAX}: conexiones máximas del pool (opcional, 10 por defecto; 5 en capa gratuita)</li>
 *   <li>{@code JAGUAR_DB_TIMEOUT_MS}: espera máxima por una conexión, en milisegundos (opcional, 3000 por defecto;
 *       en nube gratuita conviene subirlo, p. ej. 15000, porque la base puede estar dormida)</li>
 * </ul>
 *
 * <p>No hay valores por defecto para las credenciales: si faltan, la aplicación falla al arrancar.
 * En cambio, si la base no responde al arrancar, el pool se crea igual y reintenta después, de modo que
 * el servidor pueda levantar y {@code /health} informe el estado (necesario con bases que se duermen).</p>
 */
public final class FabricaDataSource {

    private static final int POOL_MAXIMO_POR_DEFECTO = 10;
    private static final int ESPERA_CONEXION_POR_DEFECTO_MS = 3_000; // RNF-1: respuesta rápida; mejor fallar pronto
    private static final int ESPERA_CONEXION_MINIMA_MS = 250;        // mínimo que acepta HikariCP

    private FabricaDataSource() { }

    public static DataSource desdeEntorno() {
        return desdeVariables(System.getenv());
    }

    /** Variante con un mapa explícito (útil en pruebas). */
    public static DataSource desdeVariables(Map<String, String> variables) {
        HikariConfig config = new HikariConfig();
        config.setPoolName("jaguar-pool");
        config.setJdbcUrl(requerida(variables, "JAGUAR_DB_URL"));
        config.setUsername(requerida(variables, "JAGUAR_DB_USER"));
        config.setPassword(requerida(variables, "JAGUAR_DB_PASSWORD"));
        config.setMaximumPoolSize(entero(variables, "JAGUAR_DB_POOL_MAX", POOL_MAXIMO_POR_DEFECTO));
        config.setConnectionTimeout(esperaConexion(variables));
        config.setInitializationFailTimeout(-1); // no abortar el arranque si la base aún está despertando
        return new HikariDataSource(config);
    }

    static int esperaConexion(Map<String, String> variables) {
        int ms = entero(variables, "JAGUAR_DB_TIMEOUT_MS", ESPERA_CONEXION_POR_DEFECTO_MS);
        if (ms < ESPERA_CONEXION_MINIMA_MS) {
            throw new IllegalStateException("JAGUAR_DB_TIMEOUT_MS debe ser al menos " + ESPERA_CONEXION_MINIMA_MS);
        }
        return ms;
    }

    static String requerida(Map<String, String> variables, String nombre) {
        String valor = variables.get(nombre);
        if (valor == null || valor.isBlank()) {
            // Solo se menciona el nombre de la variable, nunca su valor.
            throw new IllegalStateException("Falta la variable de entorno obligatoria " + nombre);
        }
        return valor;
    }

    static int entero(Map<String, String> variables, String nombre, int porDefecto) {
        String valor = variables.get(nombre);
        if (valor == null || valor.isBlank()) {
            return porDefecto;
        }
        try {
            int n = Integer.parseInt(valor.trim());
            if (n < 1) {
                throw new NumberFormatException();
            }
            return n;
        } catch (NumberFormatException e) {
            throw new IllegalStateException(nombre + " debe ser un entero positivo");
        }
    }
}
