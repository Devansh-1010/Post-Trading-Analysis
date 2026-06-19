package com.posttrade.report.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Builder
public class DailyReportResponse {

    private Long userId;
    private LocalDate date;
    private BigDecimal realizedPnl;
    private long tradeCount;
    private BigDecimal winRate;
}
