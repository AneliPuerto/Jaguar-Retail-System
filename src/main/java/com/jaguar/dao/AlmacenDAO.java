package com.jaguar.dao;

import com.jaguar.db.BaseDatos;
import com.jaguar.db.MapeadorFila;
import com.jaguar.modelo.Almacen;
import java.sql.Connection;
import java.util.List;
import java.util.Optional;

/** Acceso a la tabla {@code bodegas} (almacenes). */
public class AlmacenDAO {

    public static final String SQL_LISTAR = "SELECT id, nombre FROM bodegas ORDER BY id";
    public static final String SQL_POR_ID = "SELECT id, nombre FROM bodegas WHERE id = ?";

    public static final MapeadorFila<Almacen> MAPEADOR = rs -> new Almacen(rs.getInt("id"), rs.getString("nombre"));

    private final BaseDatos bd;

    public AlmacenDAO(BaseDatos bd) {
        this.bd = bd;
    }

    public List<Almacen> listar() {
        return bd.consultar(SQL_LISTAR, MAPEADOR);
    }

    public Optional<Almacen> buscarPorId(int id) {
        return bd.consultarUno(SQL_POR_ID, MAPEADOR, id);
    }

    public Optional<Almacen> buscarPorId(Connection c, int id) {
        return bd.consultar(c, SQL_POR_ID, MAPEADOR, id).stream().findFirst();
    }
}
