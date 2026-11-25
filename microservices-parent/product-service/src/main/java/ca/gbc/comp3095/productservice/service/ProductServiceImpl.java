package ca.gbc.comp3095.productservice.service;

import ca.gbc.comp3095.productservice.dto.ProductRequest;
import ca.gbc.comp3095.productservice.dto.ProductResponse;
import ca.gbc.comp3095.productservice.model.Product;
import ca.gbc.comp3095.productservice.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.util.List;

import static ca.gbc.comp3095.productservice.config.RedisConfig.PRODUCT_CACHE;
import static ca.gbc.comp3095.productservice.config.RedisConfig.PRODUCT_LIST_CACHE;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final MongoTemplate mongoTemplate;

    @Override
    @Caching(
            put = @CachePut(cacheNames = PRODUCT_CACHE, key="#result.id()"),
            evict = @CacheEvict(cacheNames = PRODUCT_LIST_CACHE, allEntries = true)
    )
    public ProductResponse createProduct(ProductRequest productRequest) {
        log.info("Creating new product {}", productRequest);

        Product product = Product.builder()
                .name(productRequest.name())
                .description(productRequest.description())
                .price(productRequest.price())
                .build();

        //save product to the database
        productRepository.save(product);
        log.info("Saved product {}", product);

        return new ProductResponse(product.getId(), product.getName(),
                product.getDescription(), product.getPrice());
    }

    @Override
    @Cacheable(cacheNames = PRODUCT_LIST_CACHE, key="'all'")
    public List<ProductResponse> getAllProducts() {

        log.info("Return a List of all products");
        List<Product> products = productRepository.findAll();

        return products.stream()
                .map(this::maptoProductResponse).toList();
    }

    @Override
    // Key must come from the argument: @Cacheable computes it BEFORE the method runs, so #result is unavailable.
    @Cacheable(cacheNames = PRODUCT_CACHE, key = "#productId")
    public ProductResponse getProductById(String productId) {
        log.info("Getting product by id {}", productId);
        return productRepository.findById(productId)
                .map(this::maptoProductResponse)
                .orElse(null);
    }

    private ProductResponse maptoProductResponse(Product product) {
        return new ProductResponse(product.getId(), product.getName(),
                product.getDescription(), product.getPrice());
    }


    @Override
    @Caching(
            evict = {
                    @CacheEvict(cacheNames = PRODUCT_CACHE, key = "#productId"),
                    @CacheEvict(cacheNames = PRODUCT_LIST_CACHE, allEntries = true)
            }
    )
    public String updateProduct(String productId, ProductRequest productRequest) {

        log.info("Updating product {}", productId);

        Query query = new Query();
        query.addCriteria(Criteria.where("id").is(productId));
        Product product = mongoTemplate.findOne(query, Product.class);

        if(product != null) {
            product.setName(productRequest.name());
            product.setDescription(productRequest.description());
            product.setPrice(productRequest.price());
            return productRepository.save(product).getId();
        }

        return productId;
    }

    @Override
    @Caching(
            evict = {
                    @CacheEvict(cacheNames = PRODUCT_CACHE, key = "#productId"),
                    @CacheEvict(cacheNames = PRODUCT_LIST_CACHE, allEntries = true)
            }
    )
    public void deleteProduct(String productId) {
        log.info("Deleting product {}", productId);
        productRepository.deleteById(productId);
    }
}
