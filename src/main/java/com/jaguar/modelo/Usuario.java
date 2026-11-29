package com.jaguar.modelo;

/**
 * Clase base abstracta de los usuarios del sistema (ver diagrama de clases).
 * No guarda la contraseña ni su hash: eso permanece dentro de {@code UsuarioDAO}.
 */
public abstract class Usuario {

    private final int id;
    private final String nombre;
    private final String usuario;
    private final Rol rol;
    private final Integer bodegaId; // null para el Administrador Central

    protected Usuario(int id, String nombre, String usuario, Rol rol, Integer bodegaId) {
        this.id = id;
        this.nombre = nombre;
        this.usuario = usuario;
        this.rol = rol;
        this.bodegaId = bodegaId;
    }

    public int getId() { return id; }
    public String getNombre() { return nombre; }
    /** Nombre de usuario con el que inicia sesión. */
    public String getUsuario() { return usuario; }
    public Rol getRol() { return rol; }
    public Integer getBodegaId() { return bodegaId; }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "{id=" + id + ", usuario='" + usuario + "', rol=" + rol + "}";
    }
}
