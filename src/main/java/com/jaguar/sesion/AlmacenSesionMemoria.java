package com.jaguar.sesion;

import java.util.Optional;

/** Implementación en memoria de {@link AlmacenSesion}, para pruebas o una aplicación de consola. */
public class AlmacenSesionMemoria implements AlmacenSesion {

    private Sesion sesion;

    @Override
    public void guardar(Sesion sesion) {
        this.sesion = sesion;
    }

    @Override
    public Optional<Sesion> obtener() {
        return Optional.ofNullable(sesion);
    }

    @Override
    public void invalidar() {
        this.sesion = null;
    }
}
