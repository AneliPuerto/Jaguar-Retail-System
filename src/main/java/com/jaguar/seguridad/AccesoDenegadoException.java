package com.jaguar.seguridad;

import com.jaguar.modelo.Rol;

/** Se lanza cuando un rol intenta una acción que no tiene permitida. La capa web debe responder HTTP 403. */
public class AccesoDenegadoException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public AccesoDenegadoException(Rol rol, Accion accion) {
        super("El rol " + rol + " no tiene permiso para " + accion);
    }

    public AccesoDenegadoException(String mensaje) {
        super(mensaje);
    }
}
