package com.posttrade.analytics.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class PerformanceMetrics {

    private Long userId;
    private BigDecimal winRate;
    private BigDecimal averageProfit;
    private BigDecimal averageLoss;
    private BigDecimal riskRewardRatio;
    private long winningTrades;
    private long losingTrades;
    private long totalRoundTrips;
}
