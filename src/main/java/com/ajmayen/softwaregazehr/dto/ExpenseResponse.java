package com.ajmayen.softwaregazehr.dto;

import com.ajmayen.softwaregazehr.model.ExpenseTag;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class ExpenseResponse {
    private Long id;
    private String billType;
    private BigDecimal amount;
    private String comment;
    private ExpenseTag tag;
    private LocalDate date;
    private boolean hasSlip;
    private String imageType;
    private String fileName;
    private Long fileSize;
    private String slipDownloadUrl;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
