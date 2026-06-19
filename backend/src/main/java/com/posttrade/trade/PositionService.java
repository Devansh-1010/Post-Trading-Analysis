package com.posttrade.trade;

import com.posttrade.analytics.AnalyticsCacheService;
import com.posttrade.common.ApiException;
import com.posttrade.trade.dto.TradeRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PositionService {

    private final PositionRepository positionRepository;
    private final AnalyticsCacheService cacheService;

    @Transactional
    public void applyTrade(Trade trade) {
        Position position = positionRepository.findByUserIdAndSymbol(trade.getUserId(), trade.getSymbol())
                .orElseGet(() -> {
                    Position p = new Position();
                    p.setUserId(trade.getUserId());
                    p.setSymbol(trade.getSymbol());
                    p.setQuantity(0);
                    p.setAveragePrice(BigDecimal.ZERO);
                    return p;
                });

        if (trade.getTradeType() == TradeType.BUY) {
            applyBuy(position, trade);
        } else {
            applySell(position, trade);
        }

        if (position.getQuantity() == 0) {
            if (position.getId() != null) {
                positionRepository.delete(position);
            }
        } else {
            positionRepository.save(position);
        }

        cacheService.evictUserCache(trade.getUserId());
    }

    @Transactional
    public void rebuildPositionsForUser(Long userId, List<Trade> trades) {
        positionRepository.findByUserId(userId).forEach(positionRepository::delete);

        for (Trade trade : trades) {
            Position position = positionRepository.findByUserIdAndSymbol(userId, trade.getSymbol())
                    .orElseGet(() -> {
                        Position p = new Position();
                        p.setUserId(userId);
                        p.setSymbol(trade.getSymbol());
                        p.setQuantity(0);
                        p.setAveragePrice(BigDecimal.ZERO);
                        return p;
                    });

            if (trade.getTradeType() == TradeType.BUY) {
                applyBuy(position, trade);
            } else {
                applySell(position, trade);
            }

            if (position.getQuantity() == 0) {
                if (position.getId() != null) {
                    positionRepository.delete(position);
                }
            } else {
                positionRepository.save(position);
            }
        }

        cacheService.evictUserCache(userId);
    }

    private void applyBuy(Position position, Trade trade) {
        int oldQty = position.getQuantity();
        BigDecimal oldAvg = position.getAveragePrice();
        int newQty = oldQty + trade.getQuantity();

        BigDecimal newAvg;
        if (oldQty == 0) {
            newAvg = trade.getPrice();
        } else {
            BigDecimal totalCost = oldAvg.multiply(BigDecimal.valueOf(oldQty))
                    .add(trade.getPrice().multiply(BigDecimal.valueOf(trade.getQuantity())));
            newAvg = totalCost.divide(BigDecimal.valueOf(newQty), 2, RoundingMode.HALF_UP);
        }

        position.setQuantity(newQty);
        position.setAveragePrice(newAvg);
    }

    private void applySell(Position position, Trade trade) {
        if (position.getQuantity() < trade.getQuantity()) {
            throw new ApiException(
                    "Insufficient quantity to sell " + trade.getQuantity() + " shares of " + trade.getSymbol(),
                    HttpStatus.BAD_REQUEST);
        }

        position.setQuantity(position.getQuantity() - trade.getQuantity());
        if (position.getQuantity() == 0) {
            position.setAveragePrice(BigDecimal.ZERO);
        }
    }
}
