package com.ajmayen.softwaregazehr.model;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Entity
@Table(name = "employees")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Employee extends BaseEntity{

    // ── Basic Info ────────────────────────────────────────────────────────────
    @Column(name = "employee_id", unique = true, nullable = false)
    private String employeeId;

    @Column(nullable = false)
    private String name;

    @Column(name = "working_email", unique = true, nullable = false)
    private String workingEmail;

    @Column(name = "working_phone")
    private String workingPhone;

    @Column(name = "profile_image_url")
    private String profileImageUrl;

    @Column(name = "joining_date", nullable = false)
    private LocalDate joiningDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private EmployeeStatus status = EmployeeStatus.ACTIVE;

    private String address;

    // ── Personal Info ─────────────────────────────────────────────────────────
    @Enumerated(EnumType.STRING)
    private Gender gender;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Column(name = "personal_email")
    private String personalEmail;

    @Column(name = "personal_phone")
    private String personalPhone;

    @Column(name = "is_married")
    @Builder.Default
    private boolean married = false;

    // ── Company Relation ──────────────────────────────────────────────────────
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "location_id")
    private Location location;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shift_id")
    private Shift shift;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id")
    private Department department;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "designation_id")
    private Designation designation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "report_to_id")
    private Employee reportTo;

    @Column(name = "is_manager")
    @Builder.Default
    private boolean manager = false;

    // ── Work Info ─────────────────────────────────────────────────────────────
    @Column(name = "probation_start_date")
    private LocalDate probationStartDate;

    @Column(name = "probation_end_date")
    private LocalDate probationEndDate;

    @Column(name = "notice_start_date")
    private LocalDate noticeStartDate;

    @Column(name = "notice_end_date")
    private LocalDate noticeEndDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "employee_work_status")
    private EmployeeWorkStatus employeeWorkStatus;

    // ── Salary Details ────────────────────────────────────────────────────────
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "salary_group_id")
    private SalaryGroup salaryGroup;

    @Column(name = "annual_ctc", precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal annualCtc = BigDecimal.ZERO;

    // ── Custom Data / Documents ───────────────────────────────────────────────
    @Column(name = "driving_license_number")
    private String drivingLicenseNumber;

    @Column(name = "pan_number")
    private String panNumber;

    @Column(name = "aadhar_ssn_number")
    private String aadharSsnNumber;

    @Column(name = "voter_id_number")
    private String voterIdNumber;

    @Column(name = "driving_license_doc_url")
    private String drivingLicenseDocUrl;

    @Column(name = "aadhar_ssn_doc_url")
    private String aadharSsnDocUrl;

    @Column(name = "pan_card_doc_url")
    private String panCardDocUrl;

    @Column(name = "voter_id_doc_url")
    private String voterIdDocUrl;

    // ── Auth ──────────────────────────────────────────────────────────────────
    @OneToOne(cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    // ── Bank Accounts ─────────────────────────────────────────────────────────
    @OneToMany(mappedBy = "employee", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<BankAccount> bankAccounts;
}
