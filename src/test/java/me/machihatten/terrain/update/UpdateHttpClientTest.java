package me.machihatten.terrain.update;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.io.IOException;
import static org.junit.jupiter.api.Assertions.*;

@Timeout(20)
class UpdateHttpClientTest {
    @Test void realHttpTransportReadsMetadataRejectsErrorsRedirectsAndOversizedResponses() throws Exception {
        var server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/ok", e -> { byte[] body = "{\"schemaVersion\":1,\"mods\":[]}".getBytes(StandardCharsets.UTF_8); e.sendResponseHeaders(200, body.length); e.getResponseBody().write(body); e.close(); });
        server.createContext("/error", e -> { e.sendResponseHeaders(503, -1); e.close(); });
        server.createContext("/redirect", e -> { e.getResponseHeaders().set("Location", "/ok"); e.sendResponseHeaders(302, -1); e.close(); });
        server.createContext("/large", e -> { byte[] body = new byte[UpdateHttpClient.MAX_BYTES + 1]; e.sendResponseHeaders(200, body.length); try { e.getResponseBody().write(body); } catch (IOException ignored) {} finally { e.close(); } });
        server.start();
        try {
            String base = "http://localhost:" + server.getAddress().getPort();
            assertTrue(UpdateHttpClient.fetch(URI.create(base + "/ok"), Duration.ofSeconds(3)).contains("schemaVersion"));
            for (String path : new String[]{"/error", "/redirect", "/large"}) assertThrows(IOException.class, () -> UpdateHttpClient.fetch(URI.create(base + path), Duration.ofSeconds(3)));
        } finally { server.stop(0); }
    }
    @Test void unreachableEndpointFailsWithinRequestTimeout() throws Exception {
        int port; try (var socket = new java.net.ServerSocket(0)) { port = socket.getLocalPort(); }
        final int closedPort = port;
        assertThrows(IOException.class, () -> UpdateHttpClient.fetch(URI.create("http://localhost:" + closedPort + "/updates"), Duration.ofMillis(250)));
    }
}
