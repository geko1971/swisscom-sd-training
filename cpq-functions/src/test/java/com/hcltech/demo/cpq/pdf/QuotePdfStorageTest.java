package com.hcltech.demo.cpq.pdf;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class QuotePdfStorageTest {
    @Test
    void postsBase64AndReturnsTheBrowserDownloadUrlOnlyAfterConfirmation() throws Exception {
        var json = new ObjectMapper();
        var payload = new AtomicReference<JsonNode>();
        var method = new AtomicReference<String>();
        var contentType = new AtomicReference<String>();
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/pdf", exchange -> {
            try (exchange) {
                method.set(exchange.getRequestMethod());
                contentType.set(exchange.getRequestHeaders().getFirst("Content-Type"));
                payload.set(json.readTree(exchange.getRequestBody()));
                byte[] body = "{\"status\":\"saved\",\"filename\":\"quote-143.pdf\"}".getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
            }
        });
        server.start();
        try {
            var result = QuotePdfStorage.upload(endpoint(server),
                QuotePdfStorage.downloadRoot("https://demo.example.com/documents/"), 143, "JVBERg==");
            assertEquals("POST", method.get());
            assertEquals("application/json", contentType.get());
            assertEquals(json.valueToTree(Map.of("filename", "quote-143.pdf", "base64", "JVBERg==")), payload.get());
            assertEquals(Map.of("pdffilename", "quote-143.pdf",
                "pdfurl", "https://demo.example.com/documents/api/pdf/quote-143.pdf"), result);
        } finally {
            server.stop(0);
        }
    }

    @Test
    void rejectsAnHttpErrorOrAnUnexpectedFilename() throws Exception {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/pdf", exchange -> {
            try (exchange) {
                exchange.sendResponseHeaders(503, -1);
            }
        });
        server.createContext("/api/pdf/wrong-name", exchange -> {
            try (exchange) {
                byte[] body = "{\"status\":\"saved\",\"filename\":\"other.pdf\"}".getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
            }
        });
        server.start();
        try {
            URI root = QuotePdfStorage.downloadRoot("http://localhost:15020");
            assertEquals("PDF storage returned HTTP 503", assertThrows(IOException.class,
                () -> QuotePdfStorage.upload(endpoint(server), root, 143, "JVBERg==")).getMessage());
            assertEquals("PDF storage did not confirm the expected filename", assertThrows(IOException.class,
                () -> QuotePdfStorage.upload(endpoint(server).resolve("/api/pdf/wrong-name"), root, 143, "JVBERg==")).getMessage());
        } finally {
            server.stop(0);
        }
    }

    private static URI endpoint(HttpServer server) {
        return URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/api/pdf");
    }
}
