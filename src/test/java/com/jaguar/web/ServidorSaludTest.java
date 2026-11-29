package com.jaguar.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.jaguar.db.BDFalsa;
import com.jaguar.db.BaseDatos;
import com.jaguar.db.BaseDatosException;
import com.jaguar.db.MapeadorFila;
import com.sun.net.httpserver.HttpServer;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ServidorSaludTest {

    private static BaseDatos base(boolean responde) {
        return new BaseDatos(new BDFalsa().dataSource()) {
            @Override
            @SuppressWarnings("unchecked")
            public <T> Optional<T> consultarUno(String sql, MapeadorFila<T> mapeador, Object... params) {
                if (!responde) {
                    throw new BaseDatosException("la base está dormida: detalle interno secreto");
                }
                return Optional.of((T) Integer.valueOf(1));
            }
        };
    }

    private static HttpResponse<String> pedir(HttpServer servidor, String metodo) throws Exception {
        URI uri = URI.create("http://localhost:" + servidor.getAddress().getPort() + "/health");
        HttpRequest.BodyPublisher cuerpo = HttpRequest.BodyPublishers.noBody();
        HttpRequest peticion = HttpRequest.newBuilder(uri).method(metodo, cuerpo).build();
        return HttpClient.newHttpClient().send(peticion, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void healthResponde200CuandoLaBaseContesta() throws Exception {
        HttpServer servidor = ServidorSalud.crear(0, base(true));
        servidor.start();
        try {
            HttpResponse<String> r = pedir(servidor, "GET");
            assertEquals(200, r.statusCode());
            assertEquals("{\"estado\":\"ok\"}", r.body());
        } finally {
            servidor.stop(0);
        }
    }

    @Test
    void healthResponde503SinFiltrarDetallesCuandoLaBaseFalla() throws Exception {
        HttpServer servidor = ServidorSalud.crear(0, base(false));
        servidor.start();
        try {
            HttpResponse<String> r = pedir(servidor, "GET");
            assertEquals(503, r.statusCode());
            assertEquals("{\"estado\":\"error\"}", r.body());
            assertFalse(r.body().contains("secreto"));
        } finally {
            servidor.stop(0);
        }
    }

    @Test
    void healthSoloAceptaGet() throws Exception {
        HttpServer servidor = ServidorSalud.crear(0, base(true));
        servidor.start();
        try {
            assertEquals(405, pedir(servidor, "POST").statusCode());
        } finally {
            servidor.stop(0);
        }
    }
}
