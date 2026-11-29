package com.jaguar.dao;

import com.jaguar.db.BaseDatos;
import com.jaguar.modelo.AdmonCentral;
import com.jaguar.modelo.CDU;
import com.jaguar.modelo.Rol;
import com.jaguar.modelo.Usuario;
import com.jaguar.modelo.UsuarioSucursal;
import com.jaguar.seguridad.Contrasenas;
import java.util.Optional;

/** Acceso a la tabla {@code usuarios}. El hash de la contraseña nunca sale de esta clase. */
public class UsuarioDAO {

    /**
     * Hash de relleno: cuando el usuario no existe se verifica contra él para que la respuesta tarde lo mismo
     * que con un usuario real y no se pueda descubrir qué usuarios existen midiendo tiempos.
     */
    private static final String HASH_SENUELO = Contrasenas.hashear("senuelo-no-es-una-contrasena-real");

    private static final String SQL_POR_USUARIO =
            "SELECT id, nombre, usuario, contrasena, rol, bodega_id FROM usuarios WHERE usuario = ?";

    /** Fila cruda de la tabla, incluido el hash; es privada para que no se filtre. */
    private static final class Fila {
        final int id;
        final String nombre;
        final String usuario;
        final String hash;
        final Rol rol;
        final Integer bodegaId;

        Fila(int id, String nombre, String usuario, String hash, Rol rol, Integer bodegaId) {
            this.id = id;
            this.nombre = nombre;
            this.usuario = usuario;
            this.hash = hash;
            this.rol = rol;
            this.bodegaId = bodegaId;
        }
    }

    private final BaseDatos bd;

    public UsuarioDAO(BaseDatos bd) {
        this.bd = bd;
    }

    /**
     * Busca por nombre de usuario y valida la contraseña contra el hash guardado.
     * Devuelve vacío si el usuario no existe o la contraseña es incorrecta (tardando lo mismo en ambos casos).
     */
    public Optional<Usuario> autenticar(String nombreUsuario, String contrasena) {
        if (nombreUsuario == null || contrasena == null) {
            return Optional.empty();
        }
        Optional<Fila> fila = bd.consultarUno(SQL_POR_USUARIO, rs -> {
            int bodega = rs.getInt("bodega_id");
            Integer bodegaId = rs.wasNull() ? null : bodega;
            return new Fila(rs.getInt("id"), rs.getString("nombre"), rs.getString("usuario"),
                    rs.getString("contrasena"), Rol.desdeBD(rs.getString("rol")), bodegaId);
        }, nombreUsuario);

        if (fila.isEmpty()) {
            Contrasenas.verificar(contrasena, HASH_SENUELO);
            return Optional.empty();
        }
        return fila
                .filter(f -> Contrasenas.verificar(contrasena, f.hash))
                .map(f -> construir(f.id, f.nombre, f.usuario, f.rol, f.bodegaId));
    }

    /** Inserta un usuario nuevo guardando la contraseña cifrada. */
    public void crear(String nombre, String nombreUsuario, String contrasena, Rol rol, Integer bodegaId) {
        bd.actualizar(
                "INSERT INTO usuarios (nombre, usuario, contrasena, rol, bodega_id) VALUES (?, ?, ?, ?, ?)",
                nombre, nombreUsuario, Contrasenas.hashear(contrasena), rol, bodegaId);
    }

    private static Usuario construir(int id, String nombre, String usuario, Rol rol, Integer bodegaId) {
        switch (rol) {
            case ADMINISTRADOR_CENTRAL:
                return new AdmonCentral(id, nombre, usuario);
            case VENTAS_CDU:
                return new CDU(id, nombre, usuario, bodegaId);
            default:
                return new UsuarioSucursal(id, nombre, usuario, rol, bodegaId);
        }
    }
}
