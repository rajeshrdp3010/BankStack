package com.example.gateway;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = "spring.main.web-application-type=reactive")
class GatewayCrudIntegrationTest {

    private static final String ADMIN_AUTH = "Basic dXNlcjp1c2VyMTIz";
    private static final String USER_AUTH = "Basic dGVzdDp0ZXN0MTIz";

    private static HttpServer orderServer;
    private static HttpServer inventoryServer;
    private static final List<String> inventoryProducts = new CopyOnWriteArrayList<>();

    @Autowired
    private WebTestClient webTestClient;

    @DynamicPropertySource
    static void registerRouteProperties(DynamicPropertyRegistry registry) {
        startStubServers();
        registry.add("ORDER_SERVICE_URL", () -> "http://localhost:" + orderServer.getAddress().getPort());
        registry.add("INVENTORY_SERVICE_URL", () -> "http://localhost:" + inventoryServer.getAddress().getPort());
        registry.add("PAYMENT_SERVICE_URL", () -> "http://localhost:65535");
    }

    @AfterAll
    static void stopDownstreamApps() {
        if (orderServer != null) {
            orderServer.stop(0);
        }
        if (inventoryServer != null) {
            inventoryServer.stop(0);
        }
    }

    @Test
    void shouldGetOrdersThroughGatewayForUserRole() {
        webTestClient.get()
                .uri("/orders")
                .headers(headers -> headers.setBasicAuth("test", "test123"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[0].customerName").isEqualTo("Demo User");
    }

    @Test
    void shouldCreateOrderThroughGatewayForAdminRole() {
        webTestClient.post()
                .uri("/orders")
                .headers(headers -> headers.setBasicAuth("user", "user123"))
                .bodyValue("{\"customerName\":\"Gateway Admin\",\"customerAddress\":\"1 Route Road\",\"skuCode\":\"sku-123\",\"quantity\":2,\"amount\":149.99,\"status\":\"PENDING\"}")
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.customerName").isEqualTo("Gateway Admin");
    }

    @Test
    void shouldRejectInventoryCreateForUserRoleThroughGateway() {
        webTestClient.post()
                .uri("/products")
                .headers(headers -> headers.setBasicAuth("test", "test123"))
                .bodyValue("{\"skuCode\":\"sku-777\",\"name\":\"Monitor\",\"description\":\"4K Display\",\"quantity\":8}")
                .exchange()
                .expectStatus().isForbidden();
    }

    @Test
    void shouldCreateAndReadInventoryThroughGatewayForAdminRole() {
        webTestClient.post()
                .uri("/products")
                .headers(headers -> headers.setBasicAuth("user", "user123"))
                .bodyValue("{\"skuCode\":\"sku-888\",\"name\":\"Keyboard\",\"description\":\"Mechanical Keyboard\",\"quantity\":15}")
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.skuCode").isEqualTo("sku-888");

        webTestClient.get()
                .uri("/products")
                .headers(headers -> headers.setBasicAuth("test", "test123"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[?(@.skuCode=='sku-888')]").exists();
    }

    private static void startStubServers() {
        if (orderServer == null) {
            orderServer = createServer();
            orderServer.createContext("/orders", exchange -> {
                if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                    if (isAuthorized(exchange, USER_AUTH, ADMIN_AUTH)) {
                        writeJson(exchange, 200, "[{\"id\":1,\"customerName\":\"Demo User\"}]");
                    } else {
                        writeStatus(exchange, 401);
                    }
                } else if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                    if (hasAuthorization(exchange, ADMIN_AUTH)) {
                        writeJson(exchange, 201, "{\"id\":2,\"customerName\":\"Gateway Admin\"}");
                    } else if (hasAuthorization(exchange, USER_AUTH)) {
                        writeStatus(exchange, 403);
                    } else {
                        writeStatus(exchange, 401);
                    }
                } else {
                    writeStatus(exchange, 405);
                }
            });
            orderServer.start();
        }
        if (inventoryServer == null) {
            inventoryProducts.clear();
            inventoryProducts.add("{\"id\":1,\"skuCode\":\"sku-123\",\"name\":\"Television\",\"quantity\":10}");
            inventoryProducts.add("{\"id\":2,\"skuCode\":\"sku-456\",\"name\":\"Phone\",\"quantity\":25}");
            inventoryServer = createServer();
            inventoryServer.createContext("/products", exchange -> {
                if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                    if (isAuthorized(exchange, USER_AUTH, ADMIN_AUTH)) {
                        writeJson(exchange, 200, "[" + String.join(",", inventoryProducts) + "]");
                    } else {
                        writeStatus(exchange, 401);
                    }
                } else if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                    if (hasAuthorization(exchange, ADMIN_AUTH)) {
                        String created = "{\"id\":3,\"skuCode\":\"sku-888\",\"name\":\"Keyboard\",\"quantity\":15}";
                        inventoryProducts.add(created);
                        writeJson(exchange, 201, created);
                    } else if (hasAuthorization(exchange, USER_AUTH)) {
                        writeStatus(exchange, 403);
                    } else {
                        writeStatus(exchange, 401);
                    }
                } else {
                    writeStatus(exchange, 405);
                }
            });
            inventoryServer.start();
        }
    }

    private static HttpServer createServer() {
        try {
            return HttpServer.create(new InetSocketAddress(0), 0);
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to create test server", exception);
        }
    }

    private static boolean isAuthorized(HttpExchange exchange, String... values) {
        String header = exchange.getRequestHeaders().getFirst("Authorization");
        for (String value : values) {
            if (value.equals(header)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasAuthorization(HttpExchange exchange, String value) {
        return value.equals(exchange.getRequestHeaders().getFirst("Authorization"));
    }

    private static void writeJson(HttpExchange exchange, int status, String json) throws IOException {
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, body.length);
        try (OutputStream outputStream = exchange.getResponseBody()) {
            outputStream.write(body);
        }
    }

    private static void writeStatus(HttpExchange exchange, int status) throws IOException {
        exchange.sendResponseHeaders(status, -1);
        exchange.close();
    }
}