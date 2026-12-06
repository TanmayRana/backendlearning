package com.example.backendLearning.config.redis;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.jsontype.impl.LaissezFaireSubTypeValidator;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.boot.cache.autoconfigure.RedisCacheManagerBuilderCustomizer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;

@Configuration
@EnableCaching
public class RedisConfig {

    public static final String CUSTOMER_CACHE = "customers";
    public static final String CUSTOMER_LIST_CACHE = "customers_list";
    public static final String PRODUCT_CACHE = "products";
    public static final String PRODUCT_LIST_CACHE = "products_list";
    public static final String APPOINTMENT_CACHE = "appointments";
    public static final String APPOINTMENT_LIST_CACHE = "appointments_list";
    public static final String INVOICE_CACHE = "invoices";
    public static final String INVOICE_LIST_CACHE = "invoices_list";
    public static final String PAYMENT_CACHE = "payments";
    public static final String PAYMENT_LIST_CACHE = "payments_list";
    public static final String NOTIFICATION_CACHE = "notifications";
    public static final String NOTIFICATION_LIST_CACHE = "notifications_list";

    private ObjectMapper redisObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.setVisibility(PropertyAccessor.ALL, JsonAutoDetect.Visibility.NONE);
        mapper.setVisibility(PropertyAccessor.FIELD, JsonAutoDetect.Visibility.ANY);
        mapper.activateDefaultTyping(
                LaissezFaireSubTypeValidator.instance,
                ObjectMapper.DefaultTyping.NON_FINAL,
                JsonTypeInfo.As.PROPERTY
        );
        return mapper;
    }

    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);

        GenericJackson2JsonRedisSerializer jsonSerializer = new GenericJackson2JsonRedisSerializer(redisObjectMapper());
        StringRedisSerializer stringSerializer = new StringRedisSerializer();

        template.setKeySerializer(stringSerializer);
        template.setHashKeySerializer(stringSerializer);
        template.setValueSerializer(jsonSerializer);
        template.setHashValueSerializer(jsonSerializer);
        template.afterPropertiesSet();

        return template;
    }

    @Bean
    public RedisCacheConfiguration defaultCacheConfiguration() {
        GenericJackson2JsonRedisSerializer jsonSerializer = new GenericJackson2JsonRedisSerializer(redisObjectMapper());

        return RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(10))
                .prefixCacheNameWith("backend_learning:v3:")
                .disableCachingNullValues()
                .serializeKeysWith(RedisSerializationContext.SerializationPair.fromSerializer(new StringRedisSerializer()))
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(jsonSerializer));
    }

    @Bean
    public RedisCacheManagerBuilderCustomizer redisCacheManagerBuilderCustomizer(RedisCacheConfiguration defaultCacheConfiguration) {
        return builder -> builder
                .transactionAware()
                .withCacheConfiguration(CUSTOMER_CACHE,
                        defaultCacheConfiguration.entryTtl(Duration.ofMinutes(15)))
                .withCacheConfiguration(CUSTOMER_LIST_CACHE,
                        defaultCacheConfiguration.entryTtl(Duration.ofMinutes(5)))
                .withCacheConfiguration(PRODUCT_CACHE,
                        defaultCacheConfiguration.entryTtl(Duration.ofMinutes(30)))
                .withCacheConfiguration(PRODUCT_LIST_CACHE,
                        defaultCacheConfiguration.entryTtl(Duration.ofMinutes(10)))
                .withCacheConfiguration(APPOINTMENT_CACHE,
                        defaultCacheConfiguration.entryTtl(Duration.ofMinutes(10)))
                .withCacheConfiguration(APPOINTMENT_LIST_CACHE,
                        defaultCacheConfiguration.entryTtl(Duration.ofMinutes(5)))
                .withCacheConfiguration(INVOICE_CACHE,
                        defaultCacheConfiguration.entryTtl(Duration.ofMinutes(15)))
                .withCacheConfiguration(INVOICE_LIST_CACHE,
                        defaultCacheConfiguration.entryTtl(Duration.ofMinutes(5)))
                .withCacheConfiguration(PAYMENT_CACHE,
                        defaultCacheConfiguration.entryTtl(Duration.ofMinutes(15)))
                .withCacheConfiguration(PAYMENT_LIST_CACHE,
                        defaultCacheConfiguration.entryTtl(Duration.ofMinutes(5)))
                .withCacheConfiguration(NOTIFICATION_CACHE,
                        defaultCacheConfiguration.entryTtl(Duration.ofMinutes(5)))
                .withCacheConfiguration(NOTIFICATION_LIST_CACHE,
                        defaultCacheConfiguration.entryTtl(Duration.ofMinutes(3)));
    }
}
