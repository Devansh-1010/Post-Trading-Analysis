package com.posttrade.analytics;

import com.posttrade.analytics.dto.MonthlyReturn;
import com.posttrade.analytics.dto.PerformanceMetrics;
import com.posttrade.analytics.dto.PortfolioSummary;
import com.posttrade.analytics.dto.PositionResponse;
import com.posttrade.analytics.dto.SymbolPerformance;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @GetMapping("/analytics/summary")
    public PortfolioSummary getSummary(@RequestParam Long userId) {
        return analyticsService.getSummary(userId);
    }

    @GetMapping("/analytics/performance")
    public PerformanceMetrics getPerformance(@RequestParam Long userId) {
        return analyticsService.getPerformance(userId);
    }

    @GetMapping("/analytics/monthly-returns")
    public List<MonthlyReturn> getMonthlyReturns(@RequestParam Long userId) {
        return analyticsService.getMonthlyReturns(userId);
    }

    @GetMapping("/analytics/sector-performance")
    public List<SymbolPerformance> getSectorPerformance(@RequestParam Long userId) {
        return analyticsService.getSectorPerformance(userId);
    }

    @GetMapping("/positions")
    public List<PositionResponse> getPositions(@RequestParam Long userId) {
        return analyticsService.getPositions(userId);
    }
}
