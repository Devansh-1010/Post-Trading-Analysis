package com.posttrade.analytics;

import com.posttrade.trade.Trade;
import com.posttrade.trade.TradeRepository;
import com.posttrade.trade.TradeType;
import com.posttrade.trade.PositionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnalyticsCalculatorTest {

    @Mock
    private TradeRepository tradeRepository;

    @Mock
    private PositionRepository positionRepository;

    @InjectMocks
    private AnalyticsCalculator calculator;

    @Test
    void computePerformanceCalculatesWinRateAndRiskReward() {
        List<Trade> trades = List.of(
                buy("INFY", 10, "1500", "2025-01-05T10:00:00"),
                sell("INFY", 10, "1600", "2025-01-15T11:00:00"),
                buy("TCS", 5, "3800", "2025-01-10T09:30:00"),
                sell("TCS", 5, "3700", "2025-02-01T14:00:00")
        );

        when(tradeRepository.findByUserIdOrderByExecutedAtAscIdAsc(1L)).thenReturn(trades);

        var metrics = calculator.computePerformance(1L);

        assertEquals(1, metrics.getWinningTrades());
        assertEquals(1, metrics.getLosingTrades());
        assertEquals(new BigDecimal("50.00"), metrics.getWinRate());
        assertEquals(new BigDecimal("1000.00"), metrics.getAverageProfit());
        assertEquals(new BigDecimal("-500.00"), metrics.getAverageLoss());
        assertEquals(new BigDecimal("2.00"), metrics.getRiskRewardRatio());
    }

    private Trade buy(String symbol, int qty, String price, String time) {
        return trade(symbol, TradeType.BUY, qty, price, time);
    }

    private Trade sell(String symbol, int qty, String price, String time) {
        return trade(symbol, TradeType.SELL, qty, price, time);
    }

    private Trade trade(String symbol, TradeType type, int qty, String price, String time) {
        Trade t = new Trade();
        t.setUserId(1L);
        t.setSymbol(symbol);
        t.setTradeType(type);
        t.setQuantity(qty);
        t.setPrice(new BigDecimal(price));
        t.setExecutedAt(LocalDateTime.parse(time));
        return t;
    }
}
