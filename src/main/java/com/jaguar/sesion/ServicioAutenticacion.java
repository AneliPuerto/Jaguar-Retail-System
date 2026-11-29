package com.jaguar.sesion;

import com.jaguar.dao.UsuarioDAO;
import com.jaguar.modelo.Usuario;
import java.util.Optional;

/**
 * Inicio y cierre de sesión. No guarda estado: la sesión vive en el {@link AlmacenSesion} de cada usuario,
 * por lo que una única instancia de este servicio sirve a todos los usuarios a la vez.
 */
public class ServicioAutenticacion {

    private final UsuarioDAO usuarioDAO;

    public ServicioAutenticacion(UsuarioDAO usuarioDAO) {
        this.usuarioDAO = usuarioDAO;
    }

    /**
     * Valida las credenciales y, si son correctas, guarda en el almacén la sesión (id, nombre, rol y bodega).
     * Devuelve vacío si no son válidas, sin distinguir entre usuario inexistente y contraseña incorrecta,
     * y sin alterar una sesión previa.
     */
    public Optional<Sesion> iniciarSesion(String nombreUsuario, String contrasena, AlmacenSesion almacen) {
        Optional<Usuario> usuario = usuarioDAO.autenticar(nombreUsuario, contrasena);
        if (usuario.isEmpty()) {
            return Optional.empty();
        }
        Sesion sesion = new Sesion(usuario.get());
        almacen.guardar(sesion);
        return Optional.of(sesion);
    }

    /** Cierra la sesión destruyendo lo guardado en el almacén. */
    public void cerrarSesion(AlmacenSesion almacen) {
        almacen.invalidar();
    }

    /** La sesión activa de ese almacén, si la hay. */
    public Optional<Sesion> obtenerSesion(AlmacenSesion almacen) {
        return almacen.obtener();
    }
}
