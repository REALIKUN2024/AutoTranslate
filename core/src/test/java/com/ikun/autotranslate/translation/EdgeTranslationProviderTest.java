package com.ikun.autotranslate.translation;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EdgeTranslationProviderTest {
    @Test
    void sendsJsonArrayBatchAndParsesTranslationsInOrder() throws Exception {
        AtomicReference<String> body = new AtomicReference<>();
        AtomicReference<String> query = new AtomicReference<>();
        AtomicReference<String> auth = new AtomicReference<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/translate/translatetext", exchange -> {
            query.set(exchange.getRequestURI().getQuery());
            auth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            body.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            respond(exchange, 200, "[{\"translations\":[{\"text\":\"你好\",\"to\":\"zh-Hans\"}]},"
                    + "{\"translations\":[{\"text\":\"世界\",\"to\":\"zh-Hans\"}]}]");
        });
        server.start();
        try {
            int port = server.getAddress().getPort();
            URI endpoint = URI.create("http://127.0.0.1:" + port
                    + "/translate/translatetext?to=zh-Hans&isEnterpriseClient=false");
            EdgeTranslationProvider provider = new EdgeTranslationProvider("zh-Hans", endpoint);
            assertEquals(List.of("你好", "世界"), provider.translateBatch(List.of("Hello", "World")));
            assertEquals("[\"Hello\",\"World\"]", body.get());
            assertEquals("to=zh-Hans&isEnterpriseClient=false", query.get());
            assertEquals(null, auth.get());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void rejectsCountMismatchAndMalformedResponses() {
        assertThrows(IOException.class, () -> EdgeTranslationProvider.extractTranslations(
                "[{\"translations\":[{\"text\":\"你好\"}]}]", 2));
        assertThrows(IOException.class, () -> EdgeTranslationProvider.extractTranslations(
                "{\"error\":{\"message\":\"bad\"}}", 1));
        assertThrows(IOException.class, () -> EdgeTranslationProvider.extractTranslations(
                "[{\"translations\":[]}]", 1));
        assertThrows(IOException.class, () -> EdgeTranslationProvider.extractTranslations(
                "[{\"translations\":[{\"text\":3}]}]", 1));
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }
}
