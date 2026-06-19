package com.posttrade.analytics;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AnalyticsCacheService {

    private static final String SUMMARY_KEY = "portfolio_summary:";
    private static final String MONTHLY_KEY = "monthly_pnl:";
    private static final String PERFORMANCE_KEY = "performance:";

    private final RedisTemplate<String, Object> redisTemplate;

    public void evictUserCache(Long userId) {
        redisTemplate.delete(SUMMARY_KEY + userId);
        redisTemplate.delete(MONTHLY_KEY + userId);
        redisTemplate.delete(PERFORMANCE_KEY + userId);
    }

    public String summaryKey(Long userId) {
        return SUMMARY_KEY + userId;
    }

    public String monthlyKey(Long userId) {
        return MONTHLY_KEY + userId;
    }

    public String performanceKey(Long userId) {
        return PERFORMANCE_KEY + userId;
    }
}
