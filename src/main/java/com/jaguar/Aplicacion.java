package com.jaguar;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.DataSourceTransactionManagerAutoConfiguration;

@SpringBootApplication(exclude = {
    DataSourceAutoConfiguration.class,
    DataSourceTransactionManagerAutoConfiguration.class
})
public class Aplicacion {

    private static final List<String> VARIABLES_JAGUAR_DB = List.of(
    "JAGUAR_DB_URL",
    "JAGUAR_DB_USER",
    "JAGUAR_DB_PASSWORD"
);

    public static void main(String[] args) {
        List<String> faltantes = validarVariablesJaguarDb();
        if (!faltantes.isEmpty()) {
            System.err.println(
                "[ERROR DE ARRANQUE] Faltan variables de entorno obligatorias JAGUAR_DB_*: "
                + String.join(", ", faltantes)
            );
            System.err.println(
                "Define esas variables en tu entorno antes de ejecutar mvn spring-boot:run."
            );
            System.exit(1);
        }

        SpringApplication app = new SpringApplication(Aplicacion.class);

        String puerto = System.getenv("PORT");
        int puertoServidor = leerPuerto(puerto);

        app.setDefaultProperties(
            Map.of("server.port", puertoServidor)
        );

        app.run(args);
    }

    public static List<String> validarVariablesJaguarDb() {
        List<String> faltantes = new ArrayList<>();
        for (String nombre : VARIABLES_JAGUAR_DB) {
            String valor = System.getenv(nombre);
            if (valor == null || valor.isBlank()) {
                faltantes.add(nombre);
            }
        }
        return faltantes;
    }

    public static int leerPuerto(String valor) {
        if (valor == null || valor.isBlank()) {
            return 8080;
        }

        try {
            int puerto = Integer.parseInt(valor.trim());

            if (puerto < 1 || puerto > 65535) {
                throw new IllegalStateException("Puerto fuera de rango: " + valor);
            }

            return puerto;

        } catch (NumberFormatException e) {
            throw new IllegalStateException("Puerto inválido: " + valor, e);
        }
    }
}
