package ca.gbc.comp3095.orderservice;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.testcontainers.postgresql.PostgreSQLContainer;


// Starts a full Spring application context on a random available port for integration testing
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class OrderServiceApplicationTests {

    // Spins up a real PostgreSQL instance and wires it into Spring's datasource auto-configuration.
    // Pinned to the same major version as compose.yaml so tests run against what the service runs on.
    @ServiceConnection
    static PostgreSQLContainer postgreSQLContainer = new PostgreSQLContainer("postgres:17");

    static {
        postgreSQLContainer.start();
    }

    @LocalServerPort
    private int port;

    private WebTestClient webTestClient;

    // WebTestClient is not auto-registered for servlet-based apps — build it manually with the random port
    @BeforeEach
    void setup() {
        webTestClient = WebTestClient.bindToServer()
                .baseUrl("http://localhost:" + port)
                .build();
    }

    @Test
    void placeOrderTest() {
        String orderJson = """
                {
                  "items": [
                    {
                      "skuCode": "samsung_tv_2025",
                      "price": 5000,
                      "quantity": 10
                    }
                  ]
                }
                """;

        webTestClient.post()
                .uri("/api/order")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(orderJson)
                .exchange()
                .expectStatus().isCreated()
                .expectBody(String.class)
                .isEqualTo("Order placed successfully");
    }

}