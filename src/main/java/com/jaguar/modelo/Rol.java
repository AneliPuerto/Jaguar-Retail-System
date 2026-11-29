package com.jaguar.modelo;

/** Los 4 roles definitivos del sistema (RF-1.1). El nombre del enum es el valor guardado en BD. */
public enum Rol {
    ADMINISTRADOR_CENTRAL("Administrador Central"),
    VENTAS_CDU("Ventas CDU"),
    VENTAS_SOCIALES("Ventas Sociales"),
    VENTAS_MATEMATICAS("Ventas Matemáticas");

    private final String etiqueta;

    Rol(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    /** Convierte el texto guardado en la columna {@code usuarios.rol}. */
    public static Rol desdeBD(String valor) {
        return Rol.valueOf(valor);
    }
}
