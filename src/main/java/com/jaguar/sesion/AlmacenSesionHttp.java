
package com.jaguar.sesion;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.RequestScope;

import java.util.Optional;

@Component
@RequestScope
public class AlmacenSesionHttp implements AlmacenSesion {

    private static final String ATRIBUTO_SESION = "JAGUAR_SESION";

    private final HttpServletRequest request;

    public AlmacenSesionHttp(HttpServletRequest request) {
        this.request = request;
    }

    @Override
    public void guardar(Sesion sesion) {

        HttpSession httpSession = request.getSession(true);

        // Cambia el identificador para evitar la fijación de sesión.
        request.changeSessionId();

        httpSession.setAttribute(ATRIBUTO_SESION, sesion);
    }

    @Override
    public Optional<Sesion> obtener() {

        HttpSession httpSession = request.getSession(false);

        if (httpSession == null) {
            return Optional.empty();
        }

        Object valor = httpSession.getAttribute(ATRIBUTO_SESION);

        if (valor instanceof Sesion sesion) {
            return Optional.of(sesion);
        }

        return Optional.empty();
    }

    @Override
    public void invalidar() {

        HttpSession httpSession = request.getSession(false);

        if (httpSession != null) {
            httpSession.invalidate();
        }
    }
}
