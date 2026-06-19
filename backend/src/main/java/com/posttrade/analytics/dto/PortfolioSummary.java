package com.posttrade.analytics.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class PortfolioSummary {

    private Long userId;
    private BigDecimal totalRealizedPnl;
    private BigDecimal openPositionValue;
    private long totalTrades;
    private long openPositions;
}
