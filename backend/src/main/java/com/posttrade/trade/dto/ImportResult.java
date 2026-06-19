package com.posttrade.trade.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ImportResult {

    private int imported;
    private int failed;
    private String message;
}
