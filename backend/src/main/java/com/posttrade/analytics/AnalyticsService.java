package com.posttrade.analytics;

import com.posttrade.analytics.dto.MonthlyReturn;
import com.posttrade.analytics.dto.PerformanceMetrics;
import com.posttrade.analytics.dto.PortfolioSummary;
import com.posttrade.analytics.dto.PositionResponse;
import com.posttrade.analytics.dto.SymbolPerformance;
import com.posttrade.common.ApiException;
import com.posttrade.trade.Position;
import com.posttrade.trade.PositionRepository;
import com.posttrade.user.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AnalyticsService {

    private final AnalyticsCalculator calculator;
    private final AnalyticsCacheService cacheService;
    private final RedisTemplate<String, Object> redisTemplate;
    private final PositionRepository positionRepository;
    private final UserRepository userRepository;
    private final Duration cacheTtl;
    private final ObjectMapper objectMapper;

    public PortfolioSummary getSummary(Long userId) {
        validateUser(userId);
        String key = cacheService.summaryKey(userId);
        PortfolioSummary cached = getCached(key, PortfolioSummary.class);
        if (cached != null) {
            return cached;
        }
        PortfolioSummary summary = calculator.computeSummary(userId);
        cache(key, summary);
        return summary;
    }

    public PerformanceMetrics getPerformance(Long userId) {
        validateUser(userId);
        String key = cacheService.performanceKey(userId);
        PerformanceMetrics cached = getCached(key, PerformanceMetrics.class);
        if (cached != null) {
            return cached;
        }
        PerformanceMetrics metrics = calculator.computePerformance(userId);
        cache(key, metrics);
        return metrics;
    }

    public List<MonthlyReturn> getMonthlyReturns(Long userId) {
        validateUser(userId);
        String key = cacheService.monthlyKey(userId);
        List<MonthlyReturn> cached = getCachedList(key, MonthlyReturn.class);
        if (cached != null) {
            return cached;
        }
        List<MonthlyReturn> returns = calculator.computeMonthlyReturns(userId);
        cache(key, returns);
        return returns;
    }

    public List<SymbolPerformance> getSectorPerformance(Long userId) {
        validateUser(userId);
        return calculator.computeSymbolPerformance(userId);
    }

    public List<PositionResponse> getPositions(Long userId) {
        validateUser(userId);
        return positionRepository.findByUserId(userId).stream()
                .map(this::toPositionResponse)
                .toList();
    }

    private PositionResponse toPositionResponse(Position position) {
        return PositionResponse.builder()
                .id(position.getId())
                .symbol(position.getSymbol())
                .quantity(position.getQuantity())
                .averagePrice(position.getAveragePrice())
                .marketValue(position.getAveragePrice().multiply(
                        java.math.BigDecimal.valueOf(position.getQuantity())))
                .build();
    }

    private void validateUser(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new ApiException("User not found", HttpStatus.NOT_FOUND);
        }
    }

    @SuppressWarnings("unchecked")
    private <T> T getCached(String key, Class<T> type) {
        Object value = redisTemplate.opsForValue().get(key);
        if (value == null) {
            return null;
        }
        if (type.isInstance(value)) {
            return (T) value;
        }
        return objectMapper.convertValue(value, type);
    }

    private <T> List<T> getCachedList(String key, Class<T> elementType) {
        Object value = redisTemplate.opsForValue().get(key);
        if (!(value instanceof List<?> list)) {
            return null;
        }
        return list.stream()
                .map(item -> objectMapper.convertValue(item, elementType))
                .toList();
    }

    private void cache(String key, Object value) {
        redisTemplate.opsForValue().set(key, value, cacheTtl);
    }
}
