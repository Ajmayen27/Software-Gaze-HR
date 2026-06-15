package com.ajmayen.softwaregazehr.dto;

import com.ajmayen.softwaregazehr.model.ExpenseTag;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class ExpenseRequest {
    @NotBlank(message = "Bill type is required")
    private String billType;

    @NotNull(message = "Amount is required")
    @Positive(message = "Amount must be greater than zero")
    private BigDecimal amount;

    private String comment;
    private ExpenseTag tag;

    @NotNull(message = "Expense date is required")
    private LocalDate date;
}
