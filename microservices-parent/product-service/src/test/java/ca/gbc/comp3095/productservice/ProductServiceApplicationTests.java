package ca.gbc.comp3095.productservice;

import ca.gbc.comp3095.productservice.dto.ProductResponse;
import ca.gbc.comp3095.productservice.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.testcontainers.mongodb.MongoDBContainer;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ProductServiceApplicationTests {

    // @ServiceConnection tells Spring Boot to automatically use this
    // Testcontainers MongoDB instance as the application's MongoDB connection.
    @ServiceConnection
    static MongoDBContainer mongoDbContainer = new MongoDBContainer("mongo:7.0");

    // @LocalServerPort gives us the random port number that Spring Boot
    // chose when it started the application for this test
    @LocalServerPort
    private int port;

    // @Autowired asks Spring to inject the ProductRepository bean
    // so this test can directly access and clear the MongoDB collection.
    @Autowired
    private ProductRepository productRepository;

    // WebTestClient is used to send HTTP requests to the application
    // and verify the responses during our integration tests.
    private WebTestClient webTestClient;

    // Start the container once for the entire test class (static initializer runs when the class is loaded).
    static {
        mongoDbContainer.start();
    }

    // @BeforeEach runs this setup method before every test method.
    // It resets the database and rebuilds the WebTestClient so each test starts clean.
    @BeforeEach
    void setup() {
        // Every test starts from an empty collection; without this, results depend on test execution order.
        productRepository.deleteAll();

        webTestClient = WebTestClient.bindToServer()
                .baseUrl("http://localhost:" + port)
                .build();
    }

    // --- helper: POST a product and return its generated MongoDB id ---
    private String createProductAndReturnId(String name, String description, BigDecimal price) {
        String body = """
                {
                  "name": "%s",
                  "description": "%s",
                  "price": %s
                }
                """.formatted(name, description, price.toPlainString());

        ProductResponse response = webTestClient.post()
                .uri("/api/product")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .exchange()
                .expectStatus().isCreated()
                .expectBody(ProductResponse.class)
                .returnResult()
                .getResponseBody();

        assertThat(response).isNotNull();
        return response.id();
    }

    @Test
    void createProductTest() {
        String requestBody = """
                {
                  "name": "Samsung TV",
                  "description": "Samsung TV - Model 2024",
                  "price": 2000
                }
                """;

        webTestClient.post()
                .uri("/api/product")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(requestBody)
                .exchange()
                .expectStatus().isCreated()
                .expectBody(ProductResponse.class)
                .value(product -> {
                    assertThat(product.id()).isNotNull();
                    assertThat(product.name()).isEqualTo("Samsung TV");
                    assertThat(product.description()).isEqualTo("Samsung TV - Model 2024");
                    // isEqualByComparingTo ignores BigDecimal scale (2000 vs 2000.0); isEqualTo would not.
                    assertThat(product.price()).isEqualByComparingTo(new BigDecimal("2000"));
                });
    }

    @Test
    void getProductsTest() {
        String requestBody = """
                {
                  "name": "Samsung TV",
                  "description": "Samsung TV - Model 2024",
                  "price": 2000
                }
                """;

        // Seed one product into the (now guaranteed empty) collection.
        webTestClient.post()
                .uri("/api/product")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(requestBody)
                .exchange()
                .expectStatus().isCreated();

        webTestClient.get()
                .uri("/api/product")
                .exchange()
                .expectStatus().isOk()
                .expectBodyList(ProductResponse.class)
                .value(list -> {
                    // Exactly one, because setup() cleared the collection — this is what makes get(0) safe.
                    assertThat(list).hasSize(1);
                    ProductResponse first = list.get(0);
                    assertThat(first.name()).isEqualTo("Samsung TV");
                    assertThat(first.description()).isEqualTo("Samsung TV - Model 2024");
                    assertThat(first.price()).isEqualByComparingTo(new BigDecimal("2000"));
                });
    }

    @Test
    void updateProduct_put_returns204_and_updatesResource() {
        String id = createProductAndReturnId("LG Monitor", "LG 27-inch 4K", new BigDecimal("399"));

        // A decimal price on purpose: it would come back as a Double through a raw Map and break equality.
        String updateBody = """
                {
                  "name": "LG Monitor (Updated)",
                  "description": "LG 27-inch 4K - 2025 refresh",
                  "price": 429.99
                }
                """;

        webTestClient.put()
                .uri("/api/product/" + id)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(updateBody)
                .exchange()
                .expectStatus().isNoContent()
                .expectHeader().valueEquals("Location", "/api/product/" + id);

        // Verify the update is reflected in a subsequent GET.
        webTestClient.get()
                .uri("/api/product")
                .exchange()
                .expectStatus().isOk()
                .expectBodyList(ProductResponse.class)
                .value(list -> {
                    assertThat(list).hasSize(1);
                    ProductResponse updated = list.get(0);
                    assertThat(updated.id()).isEqualTo(id);
                    assertThat(updated.name()).isEqualTo("LG Monitor (Updated)");
                    assertThat(updated.description()).isEqualTo("LG 27-inch 4K - 2025 refresh");
                    assertThat(updated.price()).isEqualByComparingTo(new BigDecimal("429.99"));
                });
    }

    @Test
    void deleteProduct_delete_returns204_and_removesResource() {
        String id = createProductAndReturnId("Temp Item", "Disposable", new BigDecimal("10"));

        // Pre-assert: product is visible before deletion.
        webTestClient.get()
                .uri("/api/product")
                .exchange()
                .expectStatus().isOk()
                .expectBodyList(ProductResponse.class)
                .value(list -> assertThat(list).extracting(ProductResponse::id).containsExactly(id));

        // Act: delete.
        webTestClient.delete()
                .uri("/api/product/" + id)
                .exchange()
                .expectStatus().isNoContent();

        // Assert: product is no longer in the list.
        webTestClient.get()
                .uri("/api/product")
                .exchange()
                .expectStatus().isOk()
                .expectBodyList(ProductResponse.class)
                .value(list -> assertThat(list).isEmpty());
    }
}
