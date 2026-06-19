package com.posttrade.report;

import com.posttrade.report.dto.DailyReportResponse;
import com.posttrade.report.dto.ReportJobResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @PostMapping("/daily")
    public DailyReportResponse generateDailyReport(
            @RequestParam Long userId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return reportService.generateDailyReport(userId, date);
    }

    @PostMapping("/monthly")
    public ReportJobResponse enqueueMonthlyReport(@RequestParam Long userId) {
        return reportService.enqueueMonthlyReport(userId);
    }

    @GetMapping("/{jobId}")
    public ReportJobResponse getJob(@PathVariable Long jobId) {
        return reportService.getJob(jobId);
    }

    @GetMapping("/{jobId}/download")
    public ResponseEntity<Resource> downloadReport(@PathVariable Long jobId) {
        Resource resource = reportService.downloadReport(jobId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=monthly-report-" + jobId + ".csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(resource);
    }
}
