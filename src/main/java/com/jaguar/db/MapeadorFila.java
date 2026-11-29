package com.jaguar.db;

import java.sql.ResultSet;
import java.sql.SQLException;

/** Convierte la fila actual de un {@link ResultSet} en un objeto de dominio. */
@FunctionalInterface
public interface MapeadorFila<T> {
    T mapear(ResultSet rs) throws SQLException;
}
