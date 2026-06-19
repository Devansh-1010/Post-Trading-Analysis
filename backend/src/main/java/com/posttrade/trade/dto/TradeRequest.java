package com.posttrade.trade.dto;

import com.posttrade.trade.TradeType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
public class TradeRequest {

    @NotNull
    private Long userId;

    @NotBlank
    private String symbol;

    @NotNull
    private TradeType type;

    @NotNull
    @Positive
    private Integer quantity;

    @NotNull
    @Positive
    private BigDecimal price;

    @NotNull
    private LocalDateTime timestamp;
}
