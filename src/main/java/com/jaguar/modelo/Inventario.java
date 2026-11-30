package com.jaguar.modelo;

/**
 * Existencia de un {@link Producto} en un {@link Almacen} (tabla {@code existencias}).
 * Es inmutable: aumentar o reducir devuelve un objeto nuevo. Estas reglas validan antes de ir a la base,
 * pero la garantía real contra existencias negativas la da el {@code UPDATE ... WHERE cantidad >= ?} de
 * {@code InventarioDAO} y el {@code CHECK (cantidad >= 0)} de la tabla.
 */
public class Inventario {

    private final Producto producto;
    private final Almacen almacen;
    private final int existencia;

    public Inventario(Producto producto, Almacen almacen, int existencia) {
        if (existencia < 0) {
            throw new IllegalArgumentException("La existencia no puede ser negativa.");
        }
        this.producto = producto;
        this.almacen = almacen;
        this.existencia = existencia;
    }

    public Producto getProducto() { return producto; }
    public Almacen getAlmacen() { return almacen; }
    public int getExistencia() { return existencia; }

    /** Nueva existencia tras sumar {@code cantidad} unidades (debe ser mayor que cero). */
    public Inventario aumentar(int cantidad) {
        validarCantidad(cantidad);
        return new Inventario(producto, almacen, Math.addExact(existencia, cantidad));
    }

    /** Nueva existencia tras restar {@code cantidad} unidades; falla si no alcanzan. */
    public Inventario reducir(int cantidad) {
        validarCantidad(cantidad);
        if (cantidad > existencia) {
            throw new IllegalStateException("Existencia insuficiente: hay " + existencia + " y se pidieron " + cantidad + ".");
        }
        return new Inventario(producto, almacen, existencia - cantidad);
    }

    private static void validarCantidad(int cantidad) {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor que cero.");
        }
    }

    @Override
    public String toString() {
        return "Inventario{producto=" + (producto == null ? null : producto.getId())
                + ", almacen=" + (almacen == null ? null : almacen.getId()) + ", existencia=" + existencia + "}";
    }
}
