package com.ajmayen.softwaregazehr.dto;

import com.ajmayen.softwaregazehr.model.PayrollRunStatus;
import com.ajmayen.softwaregazehr.model.SalaryCalculationType;
import com.ajmayen.softwaregazehr.model.SalaryComponentType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class PayrollDtos {

    @Data
    public static class SalaryComponentRequest {
        @NotBlank(message = "Component name is required")
        private String name;
        private String description;
        @NotNull(message = "Component type is required")
        private SalaryComponentType type;
        @NotNull(message = "Calculation type is required")
        private SalaryCalculationType calculationType;
        @NotNull(message = "Component value is required")
        @PositiveOrZero(message = "Component value cannot be negative")
        private BigDecimal value;
        private Integer displayOrder = 0;
        private Boolean active = true;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SalaryComponentResponse {
        private Long id;
        private String name;
        private String description;
        private SalaryComponentType type;
        private SalaryCalculationType calculationType;
        private BigDecimal value;
        private Long salaryGroupId;
        private String salaryGroupName;
        private Integer displayOrder;
        private boolean active;
    }

    @Data
    public static class PayrollRunRequest {
        @NotNull(message = "Payroll month is required")
        @Min(value = 1, message = "Payroll month must be between 1 and 12")
        @Max(value = 12, message = "Payroll month must be between 1 and 12")
        private Integer month;
        @NotNull(message = "Payroll year is required")
        @Min(value = 2000, message = "Payroll year must be valid")
        private Integer year;
        private String notes;
        private List<Long> employeeIds;
        private boolean processImmediately;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PayrollRunResponse {
        private Long id;
        private Integer month;
        private Integer year;
        private PayrollRunStatus status;
        private LocalDateTime runDate;
        private LocalDateTime approvedAt;
        private String approvedBy;
        private String notes;
        private int employeeCount;
        private BigDecimal totalGrossSalary;
        private BigDecimal totalDeductions;
        private BigDecimal totalNetSalary;
        private BigDecimal totalCtc;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EmployeePayrollResponse {
        private Long id;
        private Long payrollRunId;
        private Integer month;
        private Integer year;
        private PayrollRunStatus status;
        private Long employeeId;
        private String hrEmployeeId;
        private String employeeName;
        private String workingEmail;
        private BigDecimal basicSalary;
        private BigDecimal grossSalary;
        private BigDecimal totalEarnings;
        private BigDecimal totalDeductions;
        private BigDecimal employerContributions;
        private BigDecimal netSalary;
        private BigDecimal ctc;
        private List<PayrollItemResponse> items;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PayrollItemResponse {
        private Long id;
        private String componentName;
        private SalaryComponentType componentType;
        private SalaryCalculationType calculationType;
        private BigDecimal componentValue;
        private BigDecimal amount;
    }
}
