package com.posttrade.report;

import com.posttrade.analytics.AnalyticsCalculator;
import com.posttrade.analytics.dto.MonthlyReturn;
import com.posttrade.analytics.dto.PerformanceMetrics;
import com.posttrade.analytics.dto.PortfolioSummary;
import com.posttrade.common.ApiException;
import com.posttrade.report.dto.DailyReportResponse;
import com.posttrade.report.dto.MonthlyReportMessage;
import com.posttrade.report.dto.ReportJobResponse;
import com.posttrade.trade.Trade;
import com.posttrade.trade.TradeRepository;
import com.posttrade.trade.TradeType;
import com.posttrade.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedWriter;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.posttrade.config.RabbitMqConfig.MONTHLY_REPORT_QUEUE;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final ReportJobRepository reportJobRepository;
    private final UserRepository userRepository;
    private final TradeRepository tradeRepository;
    private final AnalyticsCalculator analyticsCalculator;
    private final RabbitTemplate rabbitTemplate;

    @Value("${posttrade.reports.output-dir:/tmp/reports}")
    private String outputDir;

    @Transactional
    public DailyReportResponse generateDailyReport(Long userId, LocalDate date) {
        validateUser(userId);
        LocalDate reportDate = date != null ? date : LocalDate.now();
        LocalDateTime start = reportDate.atStartOfDay();
        LocalDateTime end = reportDate.atTime(LocalTime.MAX);

        List<Trade> dayTrades = tradeRepository.findByUserIdOrderByExecutedAtAscIdAsc(userId).stream()
                .filter(t -> !t.getExecutedAt().isBefore(start) && !t.getExecutedAt().isAfter(end))
                .toList();
        List<Long> dayTradeIds = dayTrades.stream().map(Trade::getId).toList();
        BigDecimal dayPnl = computeDayPnl(userId, dayTradeIds);
        PerformanceMetrics performance = analyticsCalculator.computePerformance(userId);

        return DailyReportResponse.builder()
                .userId(userId)
                .date(reportDate)
                .realizedPnl(dayPnl)
                .tradeCount(dayTrades.size())
                .winRate(performance.getWinRate())
                .build();
    }

    @Transactional
    public ReportJobResponse enqueueMonthlyReport(Long userId) {
        validateUser(userId);

        ReportJob job = new ReportJob();
        job.setUserId(userId);
        job.setReportType(ReportType.MONTHLY);
        job.setStatus(ReportStatus.PENDING);
        ReportJob saved = reportJobRepository.save(job);

        rabbitTemplate.convertAndSend(MONTHLY_REPORT_QUEUE, new MonthlyReportMessage(saved.getId(), userId));
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public ReportJobResponse getJob(Long jobId) {
        ReportJob job = reportJobRepository.findById(jobId)
                .orElseThrow(() -> new ApiException("Report job not found", HttpStatus.NOT_FOUND));
        return toResponse(job);
    }

    @Transactional(readOnly = true)
    public Resource downloadReport(Long jobId) {
        ReportJob job = reportJobRepository.findById(jobId)
                .orElseThrow(() -> new ApiException("Report job not found", HttpStatus.NOT_FOUND));

        if (job.getStatus() != ReportStatus.COMPLETED || job.getFilePath() == null) {
            throw new ApiException("Report is not ready for download", HttpStatus.BAD_REQUEST);
        }

        Path path = Path.of(job.getFilePath());
        if (!Files.exists(path)) {
            throw new ApiException("Report file not found", HttpStatus.NOT_FOUND);
        }
        return new FileSystemResource(path);
    }

    @Transactional
    public void processMonthlyReport(MonthlyReportMessage message) {
        ReportJob job = reportJobRepository.findById(message.getJobId())
                .orElseThrow(() -> new ApiException("Report job not found", HttpStatus.NOT_FOUND));

        job.setStatus(ReportStatus.PROCESSING);
        reportJobRepository.save(job);

        try {
            Path dir = Path.of(outputDir);
            Files.createDirectories(dir);
            Path file = dir.resolve("monthly-report-" + job.getId() + ".csv");

            writeMonthlyCsv(message.getUserId(), file);

            job.setStatus(ReportStatus.COMPLETED);
            job.setFilePath(file.toString());
            job.setErrorMessage(null);
        } catch (Exception e) {
            job.setStatus(ReportStatus.FAILED);
            job.setErrorMessage(e.getMessage());
        }

        reportJobRepository.save(job);
    }

    private void writeMonthlyCsv(Long userId, Path file) throws IOException {
        PortfolioSummary summary = analyticsCalculator.computeSummary(userId);
        PerformanceMetrics performance = analyticsCalculator.computePerformance(userId);
        List<MonthlyReturn> monthlyReturns = analyticsCalculator.computeMonthlyReturns(userId);

        try (BufferedWriter writer = Files.newBufferedWriter(file)) {
            writer.write("section,metric,value");
            writer.newLine();
            writer.write("summary,totalRealizedPnl," + summary.getTotalRealizedPnl());
            writer.newLine();
            writer.write("summary,openPositionValue," + summary.getOpenPositionValue());
            writer.newLine();
            writer.write("summary,totalTrades," + summary.getTotalTrades());
            writer.newLine();
            writer.write("performance,winRate," + performance.getWinRate());
            writer.newLine();
            writer.write("performance,riskRewardRatio," + performance.getRiskRewardRatio());
            writer.newLine();
            writer.write("monthly,month,realizedPnl");
            writer.newLine();
            for (MonthlyReturn monthly : monthlyReturns) {
                writer.write("monthly," + monthly.getMonth() + "," + monthly.getRealizedPnl());
                writer.newLine();
            }
        }
    }

    private BigDecimal computeDayPnl(Long userId, List<Long> dayTradeIds) {
        List<Trade> allTrades = tradeRepository.findByUserIdOrderByExecutedAtAscIdAsc(userId);
        Map<String, BigDecimal> avgCostBySymbol = new HashMap<>();
        Map<String, Integer> qtyBySymbol = new HashMap<>();
        BigDecimal dayPnl = BigDecimal.ZERO;

        for (Trade trade : allTrades) {
            String symbol = trade.getSymbol();
            if (trade.getTradeType() == TradeType.BUY) {
                int oldQty = qtyBySymbol.getOrDefault(symbol, 0);
                BigDecimal oldAvg = avgCostBySymbol.getOrDefault(symbol, BigDecimal.ZERO);
                int newQty = oldQty + trade.getQuantity();
                BigDecimal newAvg = newQty == 0 ? BigDecimal.ZERO :
                        oldAvg.multiply(BigDecimal.valueOf(oldQty))
                                .add(trade.getPrice().multiply(BigDecimal.valueOf(trade.getQuantity())))
                                .divide(BigDecimal.valueOf(newQty), 2, java.math.RoundingMode.HALF_UP);
                qtyBySymbol.put(symbol, newQty);
                avgCostBySymbol.put(symbol, newAvg);
            } else {
                BigDecimal avgCost = avgCostBySymbol.getOrDefault(symbol, BigDecimal.ZERO);
                BigDecimal pnl = trade.getPrice().subtract(avgCost)
                        .multiply(BigDecimal.valueOf(trade.getQuantity()));
                if (trade.getId() != null && dayTradeIds.contains(trade.getId())) {
                    dayPnl = dayPnl.add(pnl);
                }
                int newQty = qtyBySymbol.getOrDefault(symbol, 0) - trade.getQuantity();
                qtyBySymbol.put(symbol, Math.max(newQty, 0));
                if (newQty <= 0) {
                    avgCostBySymbol.put(symbol, BigDecimal.ZERO);
                }
            }
        }
        return dayPnl;
    }

    private void validateUser(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new ApiException("User not found", HttpStatus.NOT_FOUND);
        }
    }

    private ReportJobResponse toResponse(ReportJob job) {
        String downloadUrl = job.getStatus() == ReportStatus.COMPLETED
                ? "/api/reports/" + job.getId() + "/download"
                : null;
        return ReportJobResponse.builder()
                .jobId(job.getId())
                .userId(job.getUserId())
                .reportType(job.getReportType().name())
                .status(job.getStatus())
                .downloadUrl(downloadUrl)
                .errorMessage(job.getErrorMessage())
                .createdAt(job.getCreatedAt())
                .updatedAt(job.getUpdatedAt())
                .build();
    }
}
