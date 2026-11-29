package com.jaguar.pos.domain;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Set;

import com.jaguar.modelo.Rol;

/** Identidad y bodega obtenidas de la sesión creada por el módulo de login. */
public record SesionPOS(long usuarioId, String nombreUsuario, long bodegaId, String rol) {
    private static final Set<String> ROLES_CON_POS = Set.of(
            "ventas cdu", "ventas sociales", "ventas matematicas",
            "ventas_cdu", "ventas_sociales", "ventas_matematicas");

    public SesionPOS {
        if (usuarioId <= 0 || bodegaId <= 0) throw new IllegalArgumentException("La sesión no es válida.");
        if (nombreUsuario == null || nombreUsuario.isBlank()) throw new IllegalArgumentException("Falta el usuario.");
        if (rol == null || rol.isBlank()) throw new IllegalArgumentException("Falta el rol del usuario.");
        String rolNormalizado = Normalizer.normalize(rol.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
        if (!ROLES_CON_POS.contains(rolNormalizado)) {
            throw new IllegalArgumentException("El rol de la sesión no puede usar el punto de venta.");
        }
    }

    /** Adapta el valor de rol guardado por login al enum compartido. */
    public static Rol rolDesde(String valor) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("Falta el rol del usuario.");
        }
        String normalizado = Normalizer.normalize(valor.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
        return switch (normalizado) {
            case "administrador central", "administrador_central" -> Rol.ADMINISTRADOR_CENTRAL;
            case "ventas cdu", "ventas_cdu" -> Rol.VENTAS_CDU;
            case "ventas sociales", "ventas_sociales" -> Rol.VENTAS_SOCIALES;
            case "ventas matematicas", "ventas_matematicas" -> Rol.VENTAS_MATEMATICAS;
            default -> throw new IllegalArgumentException("El rol de la sesión no puede usar el punto de venta.");
        };
    }

    public Rol rolSistema() {
        return rolDesde(rol);
    }
}

