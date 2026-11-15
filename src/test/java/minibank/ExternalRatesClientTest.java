package minibank;

import bank.application.ExternalRatesClient;
import bank.application.dto.RateDto;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class ExternalRatesClientTest {

    @Test
    void getReturnsBodyForSuccessStatus() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/ok", exchange -> {
            byte[] body = "{\"rate\":1}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        server.start();
        try {
            String url = "http://localhost:" + server.getAddress().getPort() + "/ok";
            String body = new ExternalRatesClient().get(url);
            assertEquals("{\"rate\":1}", body);
        } finally {
            server.stop(0);
        }
    }

    @Test
    void getThrowsForNon2xxStatus() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/err", exchange -> exchange.sendResponseHeaders(500, -1));
        server.start();
        try {
            String url = "http://localhost:" + server.getAddress().getPort() + "/err";
            IllegalStateException ex = assertThrows(IllegalStateException.class,
                    () -> new ExternalRatesClient().get(url));
            assertEquals("HTTP error: 500", ex.getMessage());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void getRateParsesJsonBodyToDto() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/rate", exchange -> {
            byte[] body = "{\"currency\":\"USD\",\"value\":92.5}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        server.start();
        try {
            String url = "http://localhost:" + server.getAddress().getPort() + "/rate";
            RateDto rate = new ExternalRatesClient().getRate(url);
            assertEquals(new RateDto("USD", 92.5), rate);
        } finally {
            server.stop(0);
        }
    }
}