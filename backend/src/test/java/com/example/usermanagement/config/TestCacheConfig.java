package com.example.usermanagement.config;

import com.example.usermanagement.constant.CacheNames;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;

/**
 * In-memory cache configuration for integration tests when Redis is excluded.
 */
@TestConfiguration
@EnableCaching
public class TestCacheConfig {

    @Bean
    public CacheManager cacheManager() {
        return new ConcurrentMapCacheManager(
                CacheNames.COUNTRIES,
                CacheNames.COUNTRIES_LIST,
                CacheNames.STATES,
                CacheNames.STATES_LIST
        );
    }
}
