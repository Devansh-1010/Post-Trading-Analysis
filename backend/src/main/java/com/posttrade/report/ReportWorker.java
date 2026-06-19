package com.posttrade.report;

import com.posttrade.report.dto.MonthlyReportMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ReportWorker {

    private final ReportService reportService;

    @RabbitListener(queues = "report.monthly")
    public void handleMonthlyReport(MonthlyReportMessage message) {
        reportService.processMonthlyReport(message);
    }
}
