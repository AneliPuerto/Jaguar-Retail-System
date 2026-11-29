package com.jaguar.db;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;

/** Base de datos simulada para pruebas unitarias: registra lo que se le pide, sin conectarse a nada. */
public class BDFalsa {

    /** Eventos de la conexión: autocommit, commit, rollback, close, pool.close. */
    public final List<String> bitacora = new ArrayList<>();
    /** Sentencias ejecutadas con Statement.execute. */
    public final List<String> sentencias = new ArrayList<>();
    /** SQL de cada PreparedStatement.executeUpdate. */
    public final List<String> actualizaciones = new ArrayList<>();
    /** Parámetros pasados con setObject, en orden. */
    public final List<Object> parametros = new ArrayList<>();

    public DataSource dataSource() {
        return (DataSource) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{DataSource.class, AutoCloseable.class}, (proxy, metodo, args) -> {
                    switch (metodo.getName()) {
                        case "getConnection": return conexion();
                        case "close": bitacora.add("pool.close"); return null;
                        default: throw new UnsupportedOperationException(metodo.getName());
                    }
                });
    }

    public BaseDatos baseDatos() {
        return new BaseDatos(dataSource());
    }

    private Connection conexion() {
        return (Connection) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{Connection.class},
                (proxy, metodo, args) -> {
                    switch (metodo.getName()) {
                        case "setAutoCommit": bitacora.add("autocommit=" + args[0]); return null;
                        case "commit": bitacora.add("commit"); return null;
                        case "rollback": bitacora.add("rollback"); return null;
                        case "close": bitacora.add("close"); return null;
                        case "createStatement": return statement();
                        case "prepareStatement": return preparada((String) args[0]);
                        default: throw new UnsupportedOperationException(metodo.getName());
                    }
                });
    }

    private Statement statement() {
        return (Statement) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{Statement.class},
                (proxy, metodo, args) -> {
                    switch (metodo.getName()) {
                        case "execute": sentencias.add((String) args[0]); return Boolean.FALSE;
                        case "close": return null;
                        default: throw new UnsupportedOperationException(metodo.getName());
                    }
                });
    }

    private PreparedStatement preparada(String sql) {
        return (PreparedStatement) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{PreparedStatement.class},
                (proxy, metodo, args) -> {
                    switch (metodo.getName()) {
                        case "setObject": parametros.add(args[1]); return null;
                        case "executeUpdate": actualizaciones.add(sql); return 1;
                        case "close": return null;
                        default: throw new UnsupportedOperationException(metodo.getName());
                    }
                });
    }
}
