package com.posttrade.analytics;

import com.posttrade.analytics.dto.MonthlyReturn;
import com.posttrade.analytics.dto.PerformanceMetrics;
import com.posttrade.analytics.dto.PortfolioSummary;
import com.posttrade.analytics.dto.SymbolPerformance;
import com.posttrade.trade.Position;
import com.posttrade.trade.PositionRepository;
import com.posttrade.trade.Trade;
import com.posttrade.trade.TradeRepository;
import com.posttrade.trade.TradeType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class AnalyticsCalculator {

    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM");

    private final TradeRepository tradeRepository;
    private final PositionRepository positionRepository;

    public PortfolioSummary computeSummary(Long userId) {
        List<Trade> trades = tradeRepository.findByUserIdOrderByExecutedAtAscIdAsc(userId);
        List<Position> positions = positionRepository.findByUserId(userId);

        BigDecimal totalPnl = computeTotalRealizedPnl(trades);
        BigDecimal openValue = positions.stream()
                .map(p -> p.getAveragePrice().multiply(BigDecimal.valueOf(p.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return PortfolioSummary.builder()
                .userId(userId)
                .totalRealizedPnl(totalPnl)
                .openPositionValue(openValue)
                .totalTrades(trades.size())
                .openPositions(positions.size())
                .build();
    }

    public PerformanceMetrics computePerformance(Long userId) {
        List<Trade> trades = tradeRepository.findByUserIdOrderByExecutedAtAscIdAsc(userId);
        List<BigDecimal> roundTripPnls = computeRoundTripPnls(trades);

        long winning = roundTripPnls.stream().filter(p -> p.compareTo(BigDecimal.ZERO) > 0).count();
        long losing = roundTripPnls.stream().filter(p -> p.compareTo(BigDecimal.ZERO) < 0).count();
        long total = roundTripPnls.size();

        BigDecimal totalProfit = roundTripPnls.stream()
                .filter(p -> p.compareTo(BigDecimal.ZERO) > 0)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalLoss = roundTripPnls.stream()
                .filter(p -> p.compareTo(BigDecimal.ZERO) < 0)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal avgProfit = winning > 0
                ? totalProfit.divide(BigDecimal.valueOf(winning), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        BigDecimal avgLoss = losing > 0
                ? totalLoss.divide(BigDecimal.valueOf(losing), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        BigDecimal winRate = total > 0
                ? BigDecimal.valueOf(winning).multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        BigDecimal riskReward = avgLoss.compareTo(BigDecimal.ZERO) != 0
                ? avgProfit.divide(avgLoss.abs(), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        return PerformanceMetrics.builder()
                .userId(userId)
                .winRate(winRate)
                .averageProfit(avgProfit)
                .averageLoss(avgLoss)
                .riskRewardRatio(riskReward)
                .winningTrades(winning)
                .losingTrades(losing)
                .totalRoundTrips(total)
                .build();
    }

    public List<MonthlyReturn> computeMonthlyReturns(Long userId) {
        List<Trade> trades = tradeRepository.findByUserIdOrderByExecutedAtAscIdAsc(userId);
        Map<String, BigDecimal> monthly = new LinkedHashMap<>();

        Map<String, BigDecimal> avgCostBySymbol = new HashMap<>();
        Map<String, Integer> qtyBySymbol = new HashMap<>();

        for (Trade trade : trades) {
            String symbol = trade.getSymbol();
            if (trade.getTradeType() == TradeType.BUY) {
                int oldQty = qtyBySymbol.getOrDefault(symbol, 0);
                BigDecimal oldAvg = avgCostBySymbol.getOrDefault(symbol, BigDecimal.ZERO);
                int newQty = oldQty + trade.getQuantity();
                BigDecimal newAvg = newQty == 0 ? BigDecimal.ZERO :
                        oldAvg.multiply(BigDecimal.valueOf(oldQty))
                                .add(trade.getPrice().multiply(BigDecimal.valueOf(trade.getQuantity())))
                                .divide(BigDecimal.valueOf(newQty), 2, RoundingMode.HALF_UP);
                qtyBySymbol.put(symbol, newQty);
                avgCostBySymbol.put(symbol, newAvg);
            } else {
                BigDecimal avgCost = avgCostBySymbol.getOrDefault(symbol, BigDecimal.ZERO);
                BigDecimal pnl = trade.getPrice().subtract(avgCost)
                        .multiply(BigDecimal.valueOf(trade.getQuantity()));
                String month = trade.getExecutedAt().format(MONTH_FORMAT);
                monthly.merge(month, pnl, BigDecimal::add);

                int newQty = qtyBySymbol.getOrDefault(symbol, 0) - trade.getQuantity();
                qtyBySymbol.put(symbol, Math.max(newQty, 0));
                if (newQty <= 0) {
                    avgCostBySymbol.put(symbol, BigDecimal.ZERO);
                }
            }
        }

        return monthly.entrySet().stream()
                .map(e -> MonthlyReturn.builder().month(e.getKey()).realizedPnl(e.getValue()).build())
                .toList();
    }

    public List<SymbolPerformance> computeSymbolPerformance(Long userId) {
        List<Trade> trades = tradeRepository.findByUserIdOrderByExecutedAtAscIdAsc(userId);
        Map<String, BigDecimal> pnlBySymbol = new LinkedHashMap<>();
        Map<String, Long> countBySymbol = new HashMap<>();

        Map<String, BigDecimal> avgCostBySymbol = new HashMap<>();
        Map<String, Integer> qtyBySymbol = new HashMap<>();

        for (Trade trade : trades) {
            String symbol = trade.getSymbol();
            countBySymbol.merge(symbol, 1L, Long::sum);

            if (trade.getTradeType() == TradeType.BUY) {
                int oldQty = qtyBySymbol.getOrDefault(symbol, 0);
                BigDecimal oldAvg = avgCostBySymbol.getOrDefault(symbol, BigDecimal.ZERO);
                int newQty = oldQty + trade.getQuantity();
                BigDecimal newAvg = newQty == 0 ? BigDecimal.ZERO :
                        oldAvg.multiply(BigDecimal.valueOf(oldQty))
                                .add(trade.getPrice().multiply(BigDecimal.valueOf(trade.getQuantity())))
                                .divide(BigDecimal.valueOf(newQty), 2, RoundingMode.HALF_UP);
                qtyBySymbol.put(symbol, newQty);
                avgCostBySymbol.put(symbol, newAvg);
            } else {
                BigDecimal avgCost = avgCostBySymbol.getOrDefault(symbol, BigDecimal.ZERO);
                BigDecimal pnl = trade.getPrice().subtract(avgCost)
                        .multiply(BigDecimal.valueOf(trade.getQuantity()));
                pnlBySymbol.merge(symbol, pnl, BigDecimal::add);

                int newQty = qtyBySymbol.getOrDefault(symbol, 0) - trade.getQuantity();
                qtyBySymbol.put(symbol, Math.max(newQty, 0));
                if (newQty <= 0) {
                    avgCostBySymbol.put(symbol, BigDecimal.ZERO);
                }
            }
        }

        return pnlBySymbol.entrySet().stream()
                .map(e -> SymbolPerformance.builder()
                        .symbol(e.getKey())
                        .realizedPnl(e.getValue())
                        .tradeCount(countBySymbol.getOrDefault(e.getKey(), 0L))
                        .build())
                .toList();
    }

    public BigDecimal computeTotalRealizedPnl(List<Trade> trades) {
        return computeRoundTripPnls(trades).stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private List<BigDecimal> computeRoundTripPnls(List<Trade> trades) {
        List<BigDecimal> pnls = new ArrayList<>();
        Map<String, BigDecimal> avgCostBySymbol = new HashMap<>();
        Map<String, Integer> qtyBySymbol = new HashMap<>();

        for (Trade trade : trades) {
            String symbol = trade.getSymbol();
            if (trade.getTradeType() == TradeType.BUY) {
                int oldQty = qtyBySymbol.getOrDefault(symbol, 0);
                BigDecimal oldAvg = avgCostBySymbol.getOrDefault(symbol, BigDecimal.ZERO);
                int newQty = oldQty + trade.getQuantity();
                BigDecimal newAvg = newQty == 0 ? BigDecimal.ZERO :
                        oldAvg.multiply(BigDecimal.valueOf(oldQty))
                                .add(trade.getPrice().multiply(BigDecimal.valueOf(trade.getQuantity())))
                                .divide(BigDecimal.valueOf(newQty), 2, RoundingMode.HALF_UP);
                qtyBySymbol.put(symbol, newQty);
                avgCostBySymbol.put(symbol, newAvg);
            } else {
                BigDecimal avgCost = avgCostBySymbol.getOrDefault(symbol, BigDecimal.ZERO);
                BigDecimal pnl = trade.getPrice().subtract(avgCost)
                        .multiply(BigDecimal.valueOf(trade.getQuantity()));
                pnls.add(pnl);
                int newQty = qtyBySymbol.getOrDefault(symbol, 0) - trade.getQuantity();
                qtyBySymbol.put(symbol, Math.max(newQty, 0));
                if (newQty <= 0) {
                    avgCostBySymbol.put(symbol, BigDecimal.ZERO);
                }
            }
        }
        return pnls;
    }
}
