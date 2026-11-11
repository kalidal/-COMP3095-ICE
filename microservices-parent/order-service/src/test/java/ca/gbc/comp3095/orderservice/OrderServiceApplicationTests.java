package ca.gbc.comp3095.orderservice;

import ca.gbc.comp3095.orderservice.client.InventoryClient;
import ca.gbc.comp3095.orderservice.dto.OrderLineItemDto;
import ca.gbc.comp3095.orderservice.dto.OrderRequest;
import ca.gbc.comp3095.orderservice.repository.OrderRepository;
import ca.gbc.comp3095.orderservice.stubs.InventoryClientStub;
import com.github.tomakehurst.wiremock.WireMockServer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.wiremock.spring.ConfigureWireMock;
import org.wiremock.spring.EnableWireMock;
import org.wiremock.spring.InjectWireMock;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.AssertionsForClassTypes.assertThat;


// Starts a full Spring application context on a random available port for integration testing.
// RestTestClient is the non-reactive test client for servlet (MVC) apps, so no spring-webflux
// dependency is needed. @AutoConfigureRestTestClient binds it to the random server port for us.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@EnableWireMock(@ConfigureWireMock(
        name = "inventory-service",
        baseUrlProperties = "inventory.url"))
class OrderServiceApplicationTests {

    // Spins up a real PostgreSQL instance and wires it into Spring's datasource auto-configuration.
    // Pinned to the same major version as compose.yaml so tests run against what the service runs on.
    @ServiceConnection
    static PostgreSQLContainer postgreSQLContainer = new PostgreSQLContainer("postgres:17");

    static {
        postgreSQLContainer.start();
    }

    @InjectWireMock("inventory-service")
    private WireMockServer inventoryService;

    @LocalServerPort
    private int port;

    @Autowired
    private OrderRepository orderRepository;

    private RestTestClient restTestClient;

    @BeforeEach
    void setup(){
        //The container and server are shared, so nothing may leak into the next test
        orderRepository.deleteAll();;
        inventoryService.resetAll();

        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory();
        requestFactory.setReadTimeout(Duration.ofSeconds(10));

        restTestClient = RestTestClient.bindToServer(requestFactory)
                .baseUrl("http://localhost:" + port)
                .build();
    }


    /** POST /api/order with the given line items **/
    /** "..." means the method can accept zero, or multiple items **/
    private RestTestClient.ResponseSpec placeOrder(OrderLineItemDto... items){
        return restTestClient.post()
                .uri("/api/order")
                .body(new OrderRequest(List.of(items)))
                .exchange();
    }

    private static OrderLineItemDto line(String skuCode, String price, int quantity){
        return new OrderLineItemDto(null, null, skuCode, new BigDecimal(price), quantity);
    }


    @Test
    void placeOrder_returns201_allItemsInStock() {
        InventoryClientStub.stubInStock(inventoryService, "SKU123", 10);
        InventoryClientStub.stubInStock(inventoryService, "SKU456", 5);

        placeOrder(
                line("SKU123", "10.00", 10),
                line("SKU456", "5.00", 5))
                .expectStatus().isCreated()
                .expectBody(String.class)
                .isEqualTo("Order placed successfully");

       //Validate that our t_orders table has the one newly inserted order record
       assertThat(orderRepository.count()).isEqualTo(1);

       // Validate order-service really called inventory-service per line item (2 times on our test)
       inventoryService.verify(2, getRequestedFor(urlPathEqualTo("/api/inventory")));

    }


    @Test
    void placeOrder_return409_whenNotAllItemsInStock(){
        InventoryClientStub.stubInStock(inventoryService, "SKU123", 10);
        InventoryClientStub.stubInStock(inventoryService, "SKU456", 5);
        InventoryClientStub.stubOutOfStock(inventoryService, "DISCONTINUED_ITEM", 3);

        placeOrder(
                line("SKU123", "5000.00", 10),
                line("SKU456", "500.00", 5),
                line("DISCONTINUED_ITEM", "50.00", 3))
                .expectStatus().isEqualTo(HttpStatus.CONFLICT)
                .expectBody()
                // ProblemDetail (RFC 9457) exposes the reason in "detail", not "message"
                .jsonPath("$.detail")
                    .isEqualTo("Not in stock: DISCONTINUED_ITEM")
                .jsonPath("$.title")
                    .isEqualTo("Items out of stock");

        //Failed order requests, generate no calls to the database. Nothing saved.
        assertThat(orderRepository.count()).isZero();
        inventoryService.verify(3, getRequestedFor(urlPathEqualTo("/api/inventory")));

    }



}