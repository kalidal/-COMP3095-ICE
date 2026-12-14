package ca.gbc.comp3095.productservice.config;

import ca.gbc.comp3095.productservice.dto.ProductResponse;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.cache.RedisCacheWriter;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.type.TypeFactory;

import java.time.Duration;
import java.util.List;

@Configuration
@EnableCaching
public class RedisConfig {

    public static final String PRODUCT_CACHE = "product";
    public static final String PRODUCT_LIST_CACHE = "product-list";

    @Bean
    public RedisCacheManager cacheManager(RedisConnectionFactory connectionFactory){

        RedisCacheConfiguration defaults = RedisCacheConfiguration.defaultCacheConfig()
                .disableCachingNullValues()
                .entryTtl(Duration.ofMinutes(10));

        RedisCacheConfiguration productCache = defaults.serializeValuesWith(
                RedisSerializationContext.SerializationPair.fromSerializer(
                        new JacksonJsonRedisSerializer<>(ProductResponse.class)
                )
        );

        JavaType listOfProducts = TypeFactory.createDefaultInstance()
                .constructCollectionType(List.class, ProductResponse.class);
        RedisCacheConfiguration productListCache = defaults
                .entryTtl(Duration.ofMinutes(2))
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(
                        new JacksonJsonRedisSerializer<>(listOfProducts)
                ));


        RedisCacheWriter cacheWriter = RedisCacheWriter.create(
                connectionFactory, writer -> writer.immediateWrites());

        return RedisCacheManager.builder(cacheWriter)
                .cacheDefaults(defaults)
                .withCacheConfiguration(PRODUCT_CACHE, productCache)
                .withCacheConfiguration(PRODUCT_LIST_CACHE, productListCache)
                .disableCreateOnMissingCache()
                .build();


    }


}
