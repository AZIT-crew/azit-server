package com.youthexpedition.azit.infrastructure.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.util.List;

@Configuration
@EnableCaching
public class CacheConfig {

    public static final String LATEST_TERMS_VERSIONS = "latestTermsVersions";
    public static final String PRODUCT_LIST = "productList";
    public static final String PRODUCT_DETAIL = "productDetail";

    // 캐시별로 TTL과 최대 개수를 다르게 설정 (등록되지 않은 캐시 이름을 사용하면 예외 발생)
    @Bean
    public CacheManager cacheManager() {
        SimpleCacheManager cacheManager = new SimpleCacheManager();
        cacheManager.setCaches(List.of(
                buildCache(LATEST_TERMS_VERSIONS, Duration.ofMinutes(10), 100),
                buildCache(PRODUCT_LIST, Duration.ofMinutes(1), 500),
                buildCache(PRODUCT_DETAIL, Duration.ofMinutes(5), 500)
        ));
        return cacheManager;
    }

    private CaffeineCache buildCache(String name, Duration ttl, long maximumSize) {
        return new CaffeineCache(name, Caffeine.newBuilder()
                .expireAfterWrite(ttl)
                .maximumSize(maximumSize)
                .recordStats() // Actuator 캐시 메트릭(히트율 등) 수집용
                .build());
    }
}
