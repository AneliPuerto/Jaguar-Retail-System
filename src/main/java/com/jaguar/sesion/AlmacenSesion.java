package com.jaguar.sesion;

import java.util.Optional;

/**
 * Lugar donde se guarda la sesión de UN usuario (una instancia por navegador/petición).
 * La capa web la implementa sobre su mecanismo (p. ej. {@code HttpSession}); así este código no
 * depende de ningún framework y no comparte estado entre usuarios distintos.
 */
public interface AlmacenSesion {

    /**
     * Guarda la sesión. La implementación web debe emitir un identificador de sesión NUEVO al hacerlo
     * (en Servlets: {@code request.changeSessionId()}), para evitar la fijación de sesión.
     */
    void guardar(Sesion sesion);

    /** La sesión guardada, o vacío si no hay. */
    Optional<Sesion> obtener();

    /** Destruye la sesión por completo. */
    void invalidar();
}