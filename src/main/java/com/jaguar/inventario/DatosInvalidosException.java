package com.jaguar.inventario;

/** Datos de una solicitud de inventario que no pasan la validación. La capa web responde HTTP 400. */
public class DatosInvalidosException extends IllegalArgumentException {

    private static final long serialVersionUID = 1L;

    public DatosInvalidosException(String mensaje) {
        super(mensaje);
    }
}
