package com.posttrade.trade;

import com.posttrade.common.ApiException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PositionServiceTest {

    @Mock
    private PositionRepository positionRepository;

    @Mock
    private com.posttrade.analytics.AnalyticsCacheService cacheService;

    @InjectMocks
    private PositionService positionService;

    @Test
    void applySellRejectsOversell() {
        Position position = new Position();
        position.setId(1L);
        position.setUserId(1L);
        position.setSymbol("INFY");
        position.setQuantity(5);
        position.setAveragePrice(new BigDecimal("1500"));

        Trade sell = new Trade();
        sell.setUserId(1L);
        sell.setSymbol("INFY");
        sell.setTradeType(TradeType.SELL);
        sell.setQuantity(10);
        sell.setPrice(new BigDecimal("1600"));

        when(positionRepository.findByUserIdAndSymbol(1L, "INFY")).thenReturn(Optional.of(position));

        ApiException ex = assertThrows(ApiException.class, () -> positionService.applyTrade(sell));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        verify(positionRepository, never()).save(any());
    }
}
