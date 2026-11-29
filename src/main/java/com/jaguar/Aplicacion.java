package com.jaguar;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Punto de entrada Spring Boot. Conserva el nombre usado por el proyecto y su Dockerfile. */
@SpringBootApplication
public class Aplicacion {

    public static void main(String[] args) {
        SpringApplication.run(Aplicacion.class, args);
    }

    /** Mantiene disponible la validación del puerto usada por la aplicación y su configuración. */
    static int leerPuerto(String valor) {
        if (valor == null || valor.isBlank()) return 8080;
        try {
            int puerto = Integer.parseInt(valor.trim());
            if (puerto < 1 || puerto > 65535) throw new NumberFormatException();
            return puerto;
        } catch (NumberFormatException ex) {
            throw new IllegalStateException("PORT debe ser un número entre 1 y 65535");
        }
    }
}
