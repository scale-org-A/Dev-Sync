package com.devsync.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;

import java.time.Duration;
import java.util.Map;

/**
 * Redis cache configuration with per-cache TTLs.
 *
 * Cache keys and TTLs are chosen based on data volatility:
 * - groupMembers: changes when members are approved/rejected → 5 min
 * - predictions: expensive to compute, re-runs every 2h → 1 hour
 * - userDetails: changes only on account update → 15 min
 *
 * TRADEOFF: For single-node dev environments, set spring.cache.type=simple
 * in application-dev.yml to skip Redis dependency entirely.
 */
@Configuration
public class RedisConfig {

        @Bean
        @ConditionalOnBean(RedisConnectionFactory.class)
        public RedisCacheManager cacheManager(RedisConnectionFactory factory) {
                GenericJackson2JsonRedisSerializer jsonSerializer = new GenericJackson2JsonRedisSerializer();
                RedisSerializationContext.SerializationPair<Object> serPair = RedisSerializationContext.SerializationPair
                                .fromSerializer(jsonSerializer);

                RedisCacheConfiguration defaults = RedisCacheConfiguration.defaultCacheConfig()
                                .entryTtl(Duration.ofMinutes(10))
                                .serializeValuesWith(serPair)
                                .disableCachingNullValues();

                return RedisCacheManager.builder(factory)
                                .cacheDefaults(defaults)
                                .withInitialCacheConfigurations(Map.of(
                                                "groupMembers", defaults.entryTtl(Duration.ofMinutes(5)),
                                                "predictions", defaults.entryTtl(Duration.ofHours(1)),
                                                "userDetails", defaults.entryTtl(Duration.ofMinutes(15))))
                                .build();
        }
}
