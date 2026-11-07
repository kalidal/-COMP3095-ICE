package ca.gbc.comp3095.orderservice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.testcontainers.postgresql.PostgreSQLContainer;


// Starts a full Spring application context on a random available port for integration testing.
// RestTestClient is the non-reactive test client for servlet (MVC) apps, so no spring-webflux
// dependency is needed. @AutoConfigureRestTestClient binds it to the random server port for us.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
class OrderServiceApplicationTests {

    // Spins up a real PostgreSQL instance and wires it into Spring's datasource auto-configuration.
    // Pinned to the same major version as compose.yaml so tests run against what the service runs on.
    @ServiceConnection
    static PostgreSQLContainer postgreSQLContainer = new PostgreSQLContainer("postgres:17");

    static {
        postgreSQLContainer.start();
    }

    @Autowired
    private RestTestClient restTestClient;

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

        restTestClient.post()
                .uri("/api/order")
                .contentType(MediaType.APPLICATION_JSON)
                .body(orderJson)
                .exchange()
                .expectStatus().isCreated()
                .expectBody(String.class)
                .isEqualTo("Order placed successfully");
    }

}