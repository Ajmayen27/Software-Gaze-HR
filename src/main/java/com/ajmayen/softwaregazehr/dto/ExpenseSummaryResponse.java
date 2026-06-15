package com.ajmayen.softwaregazehr.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
public class ExpenseSummaryResponse {

    private LocalDate startDate;
    private LocalDate endDate;
    private String tag;
    private String billType;
    private long totalRecords;
    private BigDecimal totalAmount;
}
