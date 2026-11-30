package com.jaguar.inventario;

/**
 * La operación choca con el estado actual de la base (código duplicado, existencia insuficiente...).
 * Siempre se lanza antes del commit, así que no queda ningún cambio guardado. La capa web responde HTTP 409.
 */
public class ConflictoInventarioException extends IllegalStateException {

    private static final long serialVersionUID = 1L;

    public ConflictoInventarioException(String mensaje) {
        super(mensaje);
    }
}
