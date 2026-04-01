package com.ajmayen.softwaregazehr.dto;

import com.ajmayen.softwaregazehr.model.EmployeeStatus;
import com.ajmayen.softwaregazehr.model.EmployeeWorkStatus;
import com.ajmayen.softwaregazehr.model.Gender;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class EmployeeResponse {

    private Long id;
    private String employeeId;
    private String name;
    private String workingEmail;
    private String workingPhone;
    private String profileImageUrl;
    private LocalDate joiningDate;
    private EmployeeStatus status;
    private String address;

    // Personal
    private Gender gender;
    private LocalDate dateOfBirth;
    private String personalEmail;
    private String personalPhone;
    private boolean married;

    // Company Relation
    private RefInfo location;
    private RefInfo shift;
    private RefInfo department;
    private RefInfo designation;
    private ReportToInfo reportTo;
    private boolean manager;

    // Work Info
    private LocalDate probationStartDate;
    private LocalDate probationEndDate;
    private LocalDate noticeStartDate;
    private LocalDate noticeEndDate;
    private LocalDate endDate;
    private EmployeeWorkStatus employeeWorkStatus;

    // Salary
    private RefInfo salaryGroup;
    private BigDecimal annualCtc;
    private BigDecimal monthlyBasicSalary;
    private BigDecimal annualBasicSalary;

    // Documents
    private String drivingLicenseNumber;
    private String panNumber;
    private String aadharSsnNumber;
    private String voterIdNumber;
    private String drivingLicenseDocUrl;
    private String aadharSsnDocUrl;
    private String panCardDocUrl;
    private String voterIdDocUrl;

    // Bank accounts
    private List<BankAccountResponse> bankAccounts;

    // Auth
    private Long userId;
    private boolean allowLogin;

    // Audit
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // ── Nested Types ──────────────────────────────────────────────────────────

    @Data @Builder
    public static class RefInfo {
        private Long id;
        private String name;
    }

    @Data @Builder
    public static class ReportToInfo {
        private Long id;
        private String name;
        private String employeeId;
        private String profileImageUrl;
    }

    @Data @Builder
    public static class BankAccountResponse {
        private Long id;
        private String accountType;
        private String accountHolderName;
        private String accountNumber;
        private String ifscCode;
        private boolean primary;
    }
}
