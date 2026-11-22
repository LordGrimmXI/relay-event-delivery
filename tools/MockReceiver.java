import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

public class MockReceiver {

    public static void main(String[] args) throws IOException {
        int port = 9000;
        HttpServer server = HttpServer.create(
                new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0);

        server.createContext("/ok", exchange -> handle(exchange, 200, 0));
        server.createContext("/boom", exchange -> handle(exchange, 500, 0));
        server.createContext("/slow", exchange -> handle(exchange, 200, 15_000));

        server.start();
        System.out.println("Mock receiver listening on http://127.0.0.1:" + port);
        System.out.println("Paths: /ok (200), /boom (500), /slow (200 after 15 s)");
    }

    private static void handle(HttpExchange exchange, int status, long delayMillis)
            throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        String eventId = exchange.getRequestHeaders().getFirst("Relay-Event-Id");

        System.out.println(LocalTime.now()
                + " " + exchange.getRequestMethod() + " " + exchange.getRequestURI()
                + " Relay-Event-Id=" + eventId
                + " body=" + body
                + " -> will answer " + status);

        if (delayMillis > 0) {
            try {
                Thread.sleep(delayMillis);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        try {
            exchange.sendResponseHeaders(status, -1);
        } catch (IOException e) {
            // Relay may have hung up already (timeout); that is expected for /slow.
            System.out.println(LocalTime.now() + " client closed the connection before our answer");
        } finally {
            exchange.close();
        }
    }
}