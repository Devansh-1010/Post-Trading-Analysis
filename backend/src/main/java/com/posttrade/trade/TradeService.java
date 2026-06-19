package com.posttrade.trade;

import com.posttrade.common.ApiException;
import com.posttrade.trade.dto.ImportResult;
import com.posttrade.trade.dto.TradePageResponse;
import com.posttrade.trade.dto.TradeRequest;
import com.posttrade.trade.dto.TradeResponse;
import com.posttrade.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TradeService {

    private static final DateTimeFormatter CSV_DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private final TradeRepository tradeRepository;
    private final UserRepository userRepository;
    private final PositionService positionService;

    @Transactional
    public TradeResponse createTrade(TradeRequest request) {
        validateUser(request.getUserId());
        Trade trade = mapToEntity(new Trade(), request);
        Trade saved = tradeRepository.save(trade);
        positionService.applyTrade(saved);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public TradePageResponse listTrades(Long userId, String symbol, LocalDateTime from, LocalDateTime to, int page, int size) {
        validateUser(userId);
        Pageable pageable = PageRequest.of(page, size);
        Page<Trade> result = tradeRepository.findByFilters(userId, symbol, from, to, pageable);
        List<TradeResponse> content = result.getContent().stream().map(this::toResponse).toList();
        return TradePageResponse.builder()
                .content(content)
                .page(result.getNumber())
                .size(result.getSize())
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .build();
    }

    @Transactional(readOnly = true)
    public TradeResponse getTrade(Long id) {
        Trade trade = tradeRepository.findById(id)
                .orElseThrow(() -> new ApiException("Trade not found", HttpStatus.NOT_FOUND));
        return toResponse(trade);
    }

    @Transactional
    public TradeResponse updateTrade(Long id, TradeRequest request) {
        Trade trade = tradeRepository.findById(id)
                .orElseThrow(() -> new ApiException("Trade not found", HttpStatus.NOT_FOUND));
        Long userId = trade.getUserId();
        mapToEntity(trade, request);
        trade.setUserId(userId);
        Trade saved = tradeRepository.save(trade);
        tradeRepository.flush();

        List<Trade> allTrades = tradeRepository.findByUserIdOrderByExecutedAtAscIdAsc(userId);
        positionService.rebuildPositionsForUser(userId, allTrades);
        return toResponse(saved);
    }

    @Transactional
    public void deleteTrade(Long id) {
        Trade trade = tradeRepository.findById(id)
                .orElseThrow(() -> new ApiException("Trade not found", HttpStatus.NOT_FOUND));
        Long userId = trade.getUserId();
        tradeRepository.delete(trade);
        tradeRepository.flush();

        List<Trade> remaining = tradeRepository.findByUserIdOrderByExecutedAtAscIdAsc(userId);
        positionService.rebuildPositionsForUser(userId, remaining);
    }

    @Transactional
    public ImportResult importTrades(Long userId, MultipartFile file) {
        validateUser(userId);
        int imported = 0;
        int failed = 0;

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String line = reader.readLine();
            if (line == null) {
                return ImportResult.builder().imported(0).failed(0).message("Empty file").build();
            }

            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                try {
                    TradeRequest request = parseCsvLine(userId, line);
                    createTradeWithoutRebuild(request);
                    imported++;
                } catch (Exception e) {
                    failed++;
                }
            }
        } catch (Exception e) {
            throw new ApiException("Failed to import trades: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        }

        List<Trade> allTrades = tradeRepository.findByUserIdOrderByExecutedAtAscIdAsc(userId);
        positionService.rebuildPositionsForUser(userId, allTrades);

        return ImportResult.builder()
                .imported(imported)
                .failed(failed)
                .message("Import completed")
                .build();
    }

    private void createTradeWithoutRebuild(TradeRequest request) {
        Trade trade = mapToEntity(new Trade(), request);
        tradeRepository.save(trade);
    }

    private TradeRequest parseCsvLine(Long userId, String line) {
        String[] parts = line.split(",");
        if (parts.length < 5) {
            throw new ApiException("Invalid CSV row", HttpStatus.BAD_REQUEST);
        }
        TradeRequest request = new TradeRequest();
        request.setUserId(userId);
        request.setSymbol(parts[0].trim().toUpperCase());
        request.setType(TradeType.valueOf(parts[1].trim().toUpperCase()));
        request.setQuantity(Integer.parseInt(parts[2].trim()));
        request.setPrice(new BigDecimal(parts[3].trim()));
        request.setTimestamp(LocalDateTime.parse(parts[4].trim(), CSV_DATE));
        return request;
    }

    private void validateUser(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new ApiException("User not found", HttpStatus.NOT_FOUND);
        }
    }

    private Trade mapToEntity(Trade trade, TradeRequest request) {
        trade.setUserId(request.getUserId());
        trade.setSymbol(request.getSymbol().toUpperCase());
        trade.setTradeType(request.getType());
        trade.setQuantity(request.getQuantity());
        trade.setPrice(request.getPrice());
        trade.setExecutedAt(request.getTimestamp());
        return trade;
    }

    private TradeResponse toResponse(Trade trade) {
        return TradeResponse.builder()
                .id(trade.getId())
                .userId(trade.getUserId())
                .symbol(trade.getSymbol())
                .type(trade.getTradeType())
                .quantity(trade.getQuantity())
                .price(trade.getPrice())
                .timestamp(trade.getExecutedAt())
                .build();
    }
}
