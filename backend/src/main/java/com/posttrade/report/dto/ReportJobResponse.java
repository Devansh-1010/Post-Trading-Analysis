package com.posttrade.report.dto;

import com.posttrade.report.ReportStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class ReportJobResponse {

    private Long jobId;
    private Long userId;
    private String reportType;
    private ReportStatus status;
    private String downloadUrl;
    private String errorMessage;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
