package com.posttrade.trade.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class TradePageResponse {

    private List<TradeResponse> content;
    private int page;
    private int size;
    private long totalElements;
    private int totalPages;
}
