package com.jaguar.modelo;

/**
 * Almacén (bodega) donde se guarda la mercancía: el CDU (almacén central) y las boutiques de Sociales y Matemáticas.
 * Corresponde a la tabla {@code bodegas}; su id es el {@code bodega_id} que usan usuarios, existencias y ventas.
 */
public class Almacen {

    private final int id;
    private final String nombre;

    public Almacen(int id, String nombre) {
        this.id = id;
        this.nombre = nombre;
    }

    public int getId() { return id; }
    public String getNombre() { return nombre; }

    @Override
    public String toString() {
        return "Almacen{id=" + id + ", nombre='" + nombre + "'}";
    }
}
