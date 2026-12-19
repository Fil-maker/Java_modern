package payments;

import com.sun.net.httpserver.HttpServer;
import java.net.*;
import java.net.http.HttpClient;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class HttpMailerIT {
    record Request(String method, String path, String to, String body) {}

    private final BlockingQueue<Request> received = new LinkedBlockingQueue<>();
    private HttpServer server;
    private HttpClient client;
    private PaymentService service;

    @BeforeEach
    void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        client = HttpClient.newHttpClient();
        var uri = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/mail");
        service = new PaymentService(mock(PaymentService.KafkaPublisher.class),
                new HttpMailer(client, uri));
    }

    private void respondWith(int status) {
        server.createContext("/mail", exchange -> {
            try (exchange) {
                received.add(new Request(exchange.getRequestMethod(),
                        exchange.getRequestURI().toString(),
                        exchange.getRequestHeaders().getFirst("X-Recipient"),
                        new String(exchange.getRequestBody().readAllBytes(), UTF_8)));
                exchange.sendResponseHeaders(status, -1);
            }
        });
        server.start();
    }

    @AfterEach
    void stop() {
        if (server != null) server.stop(0);
        if (client != null) client.close();
    }

    @Test
    void sendsReceiptOverHttp() {
        respondWith(202);
        service.accept("PAY.7,Анна,2.5", "anna@example.test");
        assertEquals(new Request("POST", "/mail", "anna@example.test", "PAY.7 2.50"),
                received.poll());
        assertTrue(received.isEmpty());
    }

    @Test
    void reportsGatewayFailure() {
        respondWith(503);
        var error = assertThrows(IllegalStateException.class,
                () -> service.accept("PAY.7,Анна,2.5", "anna@example.test"));
        assertEquals("Mail HTTP 503", error.getMessage());
    }
}
