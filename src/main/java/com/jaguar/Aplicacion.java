package com.jaguar;

import com.jaguar.db.BaseDatos;
import com.jaguar.web.ServidorSalud;
import com.sun.net.httpserver.HttpServer;

/**
 * Punto de entrada del jar ejecutable.
 *
 * <ul>
 *   <li>Sin argumentos: levanta el servidor en el puerto de la variable {@code PORT} (8080 por defecto).</li>
 *   <li>{@code --inicializar}: crea el esquema y, si el entorno no es producción, carga los datos de ejemplo
 *       (usando {@code JAGUAR_SEED_PASSWORD} si está definida); después termina. Pensado para preparar la base
 *       en la nube desde una computadora con las variables {@code JAGUAR_DB_*} apuntando a ella.</li>
 * </ul>
 */
public final class Aplicacion {

    private static final int PUERTO_POR_DEFECTO = 8080;

    private Aplicacion() { }

    public static void main(String[] args) throws Exception {
        if (args.length > 0 && "--inicializar".equals(args[0])) {
            inicializarBase();
            return;
        }
        int puerto = leerPuerto(System.getenv("PORT"));
        HttpServer servidor = ServidorSalud.crear(puerto, BaseDatos.getInstancia());
        servidor.start();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            servidor.stop(1);
            BaseDatos.cerrarInstancia();
        }));
        System.out.println("Jaguar Retail System escuchando en el puerto " + puerto);
    }

    private static void inicializarBase() {
        BaseDatos bd = BaseDatos.getInstancia();
        try {
            bd.crearEsquema();
            System.out.println("Esquema creado o ya existente.");
            if ("produccion".equalsIgnoreCase(BaseDatos.entorno())) {
                System.out.println("Entorno de producción: no se cargan datos de ejemplo.");
            } else {
                bd.cargarDatosEjemplo();
                System.out.println("Datos de ejemplo cargados.");
            }
        } finally {
            BaseDatos.cerrarInstancia();
        }
    }

    static int leerPuerto(String valor) {
        if (valor == null || valor.isBlank()) {
            return PUERTO_POR_DEFECTO;
        }
        try {
            int puerto = Integer.parseInt(valor.trim());
            if (puerto < 1 || puerto > 65535) {
                throw new NumberFormatException();
            }
            return puerto;
        } catch (NumberFormatException e) {
            throw new IllegalStateException("PORT debe ser un número entre 1 y 65535");
        }
    }
}
