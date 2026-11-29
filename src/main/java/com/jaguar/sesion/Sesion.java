package com.jaguar.sesion;

import com.jaguar.modelo.Rol;
import com.jaguar.modelo.Usuario;
import java.io.Serializable;

/**
 * Datos del usuario con sesión iniciada: id, nombre, rol y bodega.
 * Es inmutable y serializable, así que puede guardarse en la sesión HTTP (incluso replicada entre servidores).
 * No contiene contraseña ni hash.
 */
public final class Sesion implements Serializable {

    private static final long serialVersionUID = 1L;

    private final int idUsuario;
    private final String nombre;
    private final Rol rol;
    private final Integer bodegaId; // null para el Administrador Central

    public Sesion(Usuario usuario) {
        this.idUsuario = usuario.getId();
        this.nombre = usuario.getNombre();
        this.rol = usuario.getRol();
        this.bodegaId = usuario.getBodegaId();
    }

    public int getIdUsuario() { return idUsuario; }
    public String getNombre() { return nombre; }
    public Rol getRol() { return rol; }
    public Integer getBodegaId() { return bodegaId; }
}
