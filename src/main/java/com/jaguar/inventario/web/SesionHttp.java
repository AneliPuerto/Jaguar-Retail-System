package com.jaguar.inventario.web;

import com.jaguar.modelo.AdmonCentral;
import com.jaguar.modelo.CDU;
import com.jaguar.modelo.Rol;
import com.jaguar.modelo.Usuario;
import com.jaguar.modelo.UsuarioSucursal;
import com.jaguar.sesion.Sesion;
import jakarta.servlet.http.HttpSession;
import java.text.Normalizer;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/**
 * Obtiene la {@link Sesion} de la sesión HTTP con el mismo contrato que el POS: el objeto {@code Sesion} guardado
 * en el atributo {@code "sesion"}, o los atributos sueltos {@code usuarioId}, {@code nombre}, {@code rol} y
 * {@code bodegaId}. Sin sesión válida responde 401.
 */
final class SesionHttp {

    static final String ATRIBUTO_SESION = "JAGUAR_SESION";
    private static final String SIN_SESION = "Inicia sesión para usar el inventario.";

    private SesionHttp() { }

    static Sesion leer(HttpSession http) {
        if (http == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, SIN_SESION);
        }
        Object guardada = http.getAttribute(ATRIBUTO_SESION);
        if (guardada instanceof Sesion sesion) {
            if (sesion.getRol() == null) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, SIN_SESION);
            }
            return sesion;
        }
        return desdeAtributos(http.getAttribute("usuarioId"), http.getAttribute("nombre"),
                http.getAttribute("rol"), http.getAttribute("bodegaId"));
    }

    private static Sesion desdeAtributos(Object id, Object nombre, Object rol, Object bodega) {
        if (!(id instanceof Number numero) || numero.intValue() <= 0 || !(nombre instanceof String texto)
                || texto.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, SIN_SESION);
        }
        Rol rolUsuario = rol instanceof Rol r ? r : rolDesdeTexto(rol);
        Integer bodegaId = bodega instanceof Number b ? b.intValue() : null;
        Usuario usuario;
        try {
            usuario = switch (rolUsuario) {
                case ADMINISTRADOR_CENTRAL -> new AdmonCentral(numero.intValue(), texto, "");
                case VENTAS_CDU -> new CDU(numero.intValue(), texto, "", requerirBodega(bodegaId));
                default -> new UsuarioSucursal(numero.intValue(), texto, "", rolUsuario, requerirBodega(bodegaId));
            };
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, SIN_SESION);
        }
        return new Sesion(usuario);
    }

    private static int requerirBodega(Integer bodegaId) {
        if (bodegaId == null || bodegaId <= 0) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "La sesión no tiene un almacén asignado.");
        }
        return bodegaId;
    }

    /** Acepta el nombre del enum o su etiqueta, sin distinguir mayúsculas ni acentos. */
    private static Rol rolDesdeTexto(Object valor) {
        if (!(valor instanceof String texto) || texto.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, SIN_SESION);
        }
        String normalizado = Normalizer.normalize(texto.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").replace(' ', '_').toUpperCase(Locale.ROOT);
        for (Rol r : Rol.values()) {
            if (r.name().equals(normalizado)) {
                return r;
            }
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, SIN_SESION);
    }
}
