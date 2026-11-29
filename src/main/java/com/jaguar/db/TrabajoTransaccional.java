package com.jaguar.db;

import java.sql.Connection;

/**
 * Bloque de trabajo que se ejecuta dentro de una transacción.
 * Si lanza una excepción, la transacción completa se revierte (rollback).
 */
@FunctionalInterface
public interface TrabajoTransaccional<T> {
    T ejecutar(Connection conexion) throws Exception;
}
