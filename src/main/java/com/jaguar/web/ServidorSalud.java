package com.jaguar.web;

import com.jaguar.db.BaseDatos;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;

/**
 * Servidor HTTP mínimo (solo JDK) con la ruta {@code GET /health}, para verificar el despliegue y para el
 * chequeo de salud del hosting. Es un marcador de posición: se sustituye cuando el equipo elija el framework web
 * (Spring Boot o Javalin).
 *
 * <p>Responde 200 {@code {"estado":"ok"}} si la base de datos contesta, y 503 {@code {"estado":"error"}} si no.
 * Nunca devuelve detalles internos.</p>
 */
public final class ServidorSalud {

    private ServidorSalud() { }

    /** Crea el servidor (sin iniciarlo). Puerto 0 = cualquier puerto libre. */
    public static HttpServer crear(int puerto, BaseDatos bd) throws IOException {
        HttpServer servidor = HttpServer.create(new InetSocketAddress(puerto), 0);
        servidor.createContext("/health", intercambio -> responder(intercambio, bd));
        servidor.setExecutor(Executors.newFixedThreadPool(2, r -> {
            Thread hilo = new Thread(r, "salud");
            hilo.setDaemon(true);
            return hilo;
        }));
        return servidor;
    }

    private static void responder(HttpExchange intercambio, BaseDatos bd) throws IOException {
        try (intercambio) {
            if (!"GET".equals(intercambio.getRequestMethod())) {
                enviar(intercambio, 405, "{\"estado\":\"metodo no permitido\"}");
                return;
            }
            boolean baseDisponible;
            try {
                baseDisponible = bd.consultarUno("SELECT 1", rs -> rs.getInt(1)).isPresent();
            } catch (RuntimeException e) {
                baseDisponible = false;
            }
            if (baseDisponible) {
                enviar(intercambio, 200, "{\"estado\":\"ok\"}");
            } else {
                enviar(intercambio, 503, "{\"estado\":\"error\"}");
            }
        }
    }

    private static void enviar(HttpExchange intercambio, int codigo, String json) throws IOException {
        byte[] cuerpo = json.getBytes(StandardCharsets.UTF_8);
        intercambio.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        intercambio.sendResponseHeaders(codigo, cuerpo.length);
        intercambio.getResponseBody().write(cuerpo);
    }
}
