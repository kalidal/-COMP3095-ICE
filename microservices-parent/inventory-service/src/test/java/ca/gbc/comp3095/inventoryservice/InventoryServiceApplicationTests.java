package ca.gbc.comp3095.inventoryservice;

import ca.gbc.comp3095.inventoryservice.model.Inventory;
import ca.gbc.comp3095.inventoryservice.repository.InventoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.client.RestTestClient;

// Full Spring context on a random port — exercises the real HTTP stack, Flyway, and JPA.
// RestTestClient is the non-reactive test client for servlet (MVC) apps, so no spring-webflux
// dependency is needed. @AutoConfigureRestTestClient binds it to the random server port for us.
@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
class InventoryServiceApplicationTests {

    // Injected to seed test data — no POST endpoint exists on this service.
    @Autowired
    private InventoryRepository inventoryRepository;

    @Autowired
    private RestTestClient restTestClient;

    @BeforeEach
    void setUp() {
        // Wipe between tests so each test owns its own state.
        inventoryRepository.deleteAll();
    }


    // --- isInStock: happy paths -----------------------------------------------

    @Test
    void isInStock_returns_true_when_stock_exceeds_requested_quantity() {
        inventoryRepository.save(new Inventory(null, "samsung_tv_2025", 100));

        restTestClient.get()
                .uri("/api/inventory?skuCode=samsung_tv_2025&quantity=50")
                .exchange()
                .expectStatus().isOk()
                .expectBody(Boolean.class)
                .isEqualTo(true);
    }

    @Test
    void isInStock_returns_true_when_stock_exactly_matches_requested_quantity() {
        // existsBySkuCodeAndQuantityGreaterThanEqual includes the equal case.
        inventoryRepository.save(new Inventory(null, "iphone_15", 10));

        restTestClient.get()
                .uri("/api/inventory?skuCode=iphone_15&quantity=10")
                .exchange()
                .expectStatus().isOk()
                .expectBody(Boolean.class)
                .isEqualTo(true);
    }

    // --- isInStock: sad paths -------------------------------------------------

    @Test
    void isInStock_returns_false_when_requested_quantity_exceeds_stock() {
        inventoryRepository.save(new Inventory(null, "macbook_pro_2025", 3));

        restTestClient.get()
                .uri("/api/inventory?skuCode=macbook_pro_2025&quantity=5")
                .exchange()
                .expectStatus().isOk()
                .expectBody(Boolean.class)
                .isEqualTo(false);
    }

    @Test
    void isInStock_returns_false_when_skuCode_does_not_exist() {
        restTestClient.get()
                .uri("/api/inventory?skuCode=nonexistent_sku&quantity=1")
                .exchange()
                .expectStatus().isOk()
                .expectBody(Boolean.class)
                .isEqualTo(false);
    }

}
