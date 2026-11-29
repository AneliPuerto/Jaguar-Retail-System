package com.jaguar.db;

/**
 * Excepción no verificada que envuelve cualquier error de acceso a la base de datos,
 * para que las capas superiores no dependan de {@link java.sql.SQLException}.
 */
public class BaseDatosException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public BaseDatosException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }

    public BaseDatosException(String mensaje) {
        super(mensaje);
    }
}
