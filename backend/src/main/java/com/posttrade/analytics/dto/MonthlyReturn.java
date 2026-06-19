package com.posttrade.analytics.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class MonthlyReturn {

    private String month;
    private BigDecimal realizedPnl;
}
