package com.jaguar.web;

import com.jaguar.db.BaseDatos;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Endpoint de salud atendido por el servidor web integrado de Spring Boot. */
@RestController
public class ServidorSalud {

    private final BaseDatos baseDatos;

    public ServidorSalud(BaseDatos baseDatos) {
        this.baseDatos = baseDatos;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        try {
            boolean disponible = baseDatos.consultarUno("SELECT 1", rs -> rs.getInt(1)).isPresent();
            if (disponible) return ResponseEntity.ok(Map.of("estado", "ok"));
        } catch (RuntimeException ignored) {
            // No se exponen detalles de conexión al cliente del health check.
        }
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("estado", "error"));
    }
}
