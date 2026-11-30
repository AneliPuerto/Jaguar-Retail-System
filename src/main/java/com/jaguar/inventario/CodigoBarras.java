package com.jaguar.inventario;

/**
 * Códigos de barras EAN-13 internos de la boutique.
 *
 * <p>Formato: prefijo GS1 {@code 20} (rango de circulación restringida, reservado para uso interno de la tienda,
 * así no choca con códigos de fabricante) + consecutivo de 10 dígitos (el id del producto) + dígito verificador.
 * Como el consecutivo es el id del producto, cada producto nuevo recibe un código distinto; además la columna
 * {@code productos.codigo_barras} es UNIQUE en la base de datos.</p>
 */
public final class CodigoBarras {

    public static final String PREFIJO_INTERNO = "20";
    public static final long CONSECUTIVO_MAXIMO = 9_999_999_999L;

    private CodigoBarras() { }

    /** EAN-13 para el consecutivo dado (1 a {@value #CONSECUTIVO_MAXIMO}). */
    public static String generarEan13(long consecutivo) {
        if (consecutivo < 1 || consecutivo > CONSECUTIVO_MAXIMO) {
            throw new IllegalArgumentException("Consecutivo fuera de rango para un EAN-13 interno: " + consecutivo);
        }
        String doce = PREFIJO_INTERNO + String.format("%010d", consecutivo);
        return doce + digitoVerificador(doce);
    }

    /** Dígito verificador EAN-13 de los primeros 12 dígitos (pesos 1 y 3 alternados de izquierda a derecha). */
    public static int digitoVerificador(String doceDigitos) {
        if (doceDigitos == null || !doceDigitos.matches("\\d{12}")) {
            throw new IllegalArgumentException("Se esperaban 12 dígitos");
        }
        int suma = 0;
        for (int i = 0; i < 12; i++) {
            int digito = doceDigitos.charAt(i) - '0';
            suma += (i % 2 == 0) ? digito : digito * 3;
        }
        return (10 - suma % 10) % 10;
    }

    /** ¿Son 13 dígitos con el dígito verificador correcto? */
    public static boolean esEan13Valido(String codigo) {
        if (codigo == null || !codigo.matches("\\d{13}")) {
            return false;
        }
        return digitoVerificador(codigo.substring(0, 12)) == codigo.charAt(12) - '0';
    }
}
