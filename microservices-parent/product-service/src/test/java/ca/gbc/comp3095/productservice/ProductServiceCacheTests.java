package ca.gbc.comp3095.productservice;

import ca.gbc.comp3095.productservice.config.RedisConfig;
import ca.gbc.comp3095.productservice.dto.ProductResponse;
import ca.gbc.comp3095.productservice.model.Product;
import ca.gbc.comp3095.productservice.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.cache.CacheManager;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.mongodb.MongoDBContainer;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class ProductServiceCacheTests {

    // @ServiceConnection tells Spring Boot to automatically use this
    // Testcontainers MongoDB instance as the application's MongoDB connection.
    @ServiceConnection
    static MongoDBContainer mongoDbContainer = new MongoDBContainer("mongo:7.0");

    @ServiceConnection(name = "redis")
    static GenericContainer<?> redisContainer =
            new GenericContainer<>("redis:8.2").withExposedPorts(6379);

    @LocalServerPort
    private int port;

    // @Autowired asks Spring to inject the ProductRepository bean
    // so this test can directly access and clear the MongoDB collection.
    @Autowired
    private ProductRepository productRepository;

    // RestTestClient is used to send HTTP requests to the application
    // and verify the responses during our integration tests.
    private RestTestClient restTestClient;

    @Autowired
    private CacheManager cacheManager;

    // Start the container once for the entire test class (static initializer runs when the class is loaded).
    static {
        mongoDbContainer.start();
        redisContainer.start();
    }

    // @BeforeEach runs this setup method before every test method.
    // It resets the database so each test starts clean.
    @BeforeEach
    void setup() {
        // Every test starts from an empty collection; without this, results depend on test execution order.
        productRepository.deleteAll();
        cacheManager.getCacheNames()
                .forEach(name -> Objects.requireNonNull(cacheManager.getCache(name)).invalidate());

        restTestClient = RestTestClient.bindToServer()
                .baseUrl("http://localhost:" + port)
                .build();
    }


    //--------------------------------------------
    // HELPER METHODS FOR INTEGRATION TESTS
    //--------------------------------------------
    private static String productJson(String name, String price){
        return """
                {"name": "%s", "description": "Lesson 4.2 Test Product", "price": %s}
                """.formatted(name, price);
    }

    private ProductResponse createProduct(String name, String price){

        return restTestClient.post().uri("/api/product")
                .contentType(MediaType.APPLICATION_JSON)
                .body(productJson(name, price))
                .exchange()
                .expectStatus().isCreated()
                .expectBody(ProductResponse.class)
                .returnResult().getResponseBody();

    }

    private List<ProductResponse> getAllProducts(){

        return restTestClient.get().uri("/api/product")
                .exchange()
                .expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<List<ProductResponse>>() {})
                .returnResult().getResponseBody();

    }

    private ProductResponse cachedProduct(String productId){
         return Objects.requireNonNull(cacheManager.getCache(RedisConfig.PRODUCT_CACHE))
                .get(productId, ProductResponse.class);

    }

    @Test
    void getProductId_isServedFromRedis(){

        ProductResponse created = createProduct("Laptop 15", "1299.99");

        // createProducts @CachePut has stored the response under the products id (key)
        assertThat(cachedProduct(created.id())).isEqualTo(created);

        productRepository.deleteById(created.id());

        //Retrieve product from Redis Cache
        restTestClient.get().uri("/api/product/{id}", created.id())
                .exchange()
                .expectStatus().isOk()
                .expectBody(ProductResponse.class).isEqualTo(created);

    }

    @Test
    void getAllProducts_isCached(){

        createProduct("Laptop 15", "1299.99");
        assertThat(getAllProducts()).hasSize(1);     //represents a CACHE MISS

        //Insert directly into MongoDB. ProductServiceImpl is bypassed completely
        //Redis never knows of it...
        productRepository.save(Product.builder()
                .name("Mouse 02")
                .description("Wireless mouse")
                .price(new BigDecimal(24.50)).build());

        // A write to the service evicts the list, the next read sees all three
        createProduct("Monitor 27", "349.00");
        assertThat(getAllProducts()).hasSize(3);

    }




}
