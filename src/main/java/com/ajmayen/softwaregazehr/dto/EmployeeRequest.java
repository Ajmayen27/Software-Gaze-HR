package com.ajmayen.softwaregazehr.dto;

import com.ajmayen.softwaregazehr.model.EmployeeStatus;
import com.ajmayen.softwaregazehr.model.EmployeeWorkStatus;
import com.ajmayen.softwaregazehr.model.Gender;
import com.ajmayen.softwaregazehr.validation.BangladeshiPhoneNumber;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
public class EmployeeRequest {

    // ── Tab 1: Basic Info ─────────────────────────────────────────────────────
    @NotBlank(message = "Employee name is required")
    private String name;

    // Auto-generated if not provided
    private String employeeId;

    @Email(message = "Invalid working email")
    @NotBlank(message = "Working email is required")
    private String workingEmail;

    @BangladeshiPhoneNumber
    private String workingPhone;

    private String profileImageUrl;

    @NotNull(message = "Joining date is required")
    private LocalDate joiningDate;

    private EmployeeStatus status = EmployeeStatus.ACTIVE;

    private String address;

    // Login credentials (when allowLogin is true)
    private boolean allowLogin = true;
    private String password;

    // ── Tab 2: Personal Info ──────────────────────────────────────────────────
    private Gender gender;
    private LocalDate dateOfBirth;
    private String personalEmail;
    @BangladeshiPhoneNumber
    private String personalPhone;
    private boolean married = false;

    // ── Tab 3: Company Relation ───────────────────────────────────────────────
    private Long locationId;
    private Long shiftId;
    private Long departmentId;
    private Long designationId;
    private Long reportToId;
    private boolean manager = false;

    // ── Tab 4: Work Info ──────────────────────────────────────────────────────
    private LocalDate probationStartDate;
    private LocalDate probationEndDate;
    private LocalDate noticeStartDate;
    private LocalDate noticeEndDate;
    private LocalDate endDate;
    private EmployeeWorkStatus employeeWorkStatus;

    // ── Tab 5: Salary Details ─────────────────────────────────────────────────
    private Long salaryGroupId;
    private BigDecimal annualCtc = BigDecimal.ZERO;

    // ── Tab 6: Custom Data Fields ─────────────────────────────────────────────
    // Documents
    private String drivingLicenseNumber;
    private String panNumber;
    private String voterIdNumber;

    // Document URLs (uploaded separately via file upload endpoint)
    private String drivingLicenseDocUrl;
    private String panCardDocUrl;
    private String voterIdDocUrl;

    // Bank Details
    @Valid
    private List<BankAccountRequest> bankAccounts;

    @Data
    public static class BankAccountRequest {
        private String accountType;
        private String accountHolderName;
        private String accountNumber;
        private String ifscCode;
        private boolean primary;
    }

}
