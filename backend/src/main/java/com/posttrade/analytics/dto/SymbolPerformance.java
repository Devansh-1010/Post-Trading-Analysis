package com.posttrade.analytics.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class SymbolPerformance {

    private String symbol;
    private BigDecimal realizedPnl;
    private long tradeCount;
}
