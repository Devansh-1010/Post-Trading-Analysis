package com.posttrade.analytics.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class PositionResponse {

    private Long id;
    private String symbol;
    private Integer quantity;
    private BigDecimal averagePrice;
    private BigDecimal marketValue;
}
