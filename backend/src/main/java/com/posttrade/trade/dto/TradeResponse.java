package com.posttrade.trade.dto;

import com.posttrade.trade.TradeType;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Builder
public class TradeResponse {

    private Long id;
    private Long userId;
    private String symbol;
    private TradeType type;
    private Integer quantity;
    private BigDecimal price;
    private LocalDateTime timestamp;
}
