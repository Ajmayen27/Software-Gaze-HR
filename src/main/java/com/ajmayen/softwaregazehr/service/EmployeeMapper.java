package com.ajmayen.softwaregazehr.service;

import com.ajmayen.softwaregazehr.dto.DocumentMetaResponse;
import com.ajmayen.softwaregazehr.dto.EmployeeListResponse;
import com.ajmayen.softwaregazehr.dto.EmployeeResponse;
import com.ajmayen.softwaregazehr.model.BankAccount;
import com.ajmayen.softwaregazehr.model.Employee;
import com.ajmayen.softwaregazehr.model.EmployeeDocument;
import com.ajmayen.softwaregazehr.repository.EmployeeDocumentRepository;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class EmployeeMapper {

    private final EmployeeDocumentRepository documentRepository;

    public EmployeeMapper(EmployeeDocumentRepository documentRepository) {
        this.documentRepository = documentRepository;
    }

    public EmployeeResponse toResponse(Employee e) {
        if (e == null) return null;

        // Salary calculation
        BigDecimal monthlyBasic = BigDecimal.ZERO;
        BigDecimal annualBasic = BigDecimal.ZERO;
        if (e.getAnnualCtc() != null && e.getSalaryGroup() != null
                && e.getSalaryGroup().getBasicSalaryPercentage() != null) {
            double pct = e.getSalaryGroup().getBasicSalaryPercentage();
            annualBasic = e.getAnnualCtc()
                    .multiply(BigDecimal.valueOf(pct / 100))
                    .setScale(2, RoundingMode.HALF_UP);
            monthlyBasic = annualBasic.divide(BigDecimal.valueOf(12), 2, RoundingMode.HALF_UP);
        }

        // Fetch document metadata (no binary data)
        List<DocumentMetaResponse> documents = documentRepository
                .findByEmployeeIdOrderByDocumentType(e.getId())
                .stream()
                .map(doc -> toDocumentMeta(doc, e.getId()))
                .collect(Collectors.toList());

        return EmployeeResponse.builder()
                .id(e.getId())
                .employeeId(e.getEmployeeId())
                .name(e.getName())
                .workingEmail(e.getWorkingEmail())
                .workingPhone(e.getWorkingPhone())
                .profileImageUrl(e.getProfileImageUrl())
                .joiningDate(e.getJoiningDate())
                .status(e.getStatus())
                .address(e.getAddress())
                // Personal
                .gender(e.getGender())
                .dateOfBirth(e.getDateOfBirth())
                .personalEmail(e.getPersonalEmail())
                .personalPhone(e.getPersonalPhone())
                .married(e.isMarried())
                // Company
                .location(e.getLocation() != null ?
                        EmployeeResponse.RefInfo.builder()
                                .id(e.getLocation().getId())
                                .name(e.getLocation().getName()).build() : null)
                .shift(e.getShift() != null ?
                        EmployeeResponse.RefInfo.builder()
                                .id(e.getShift().getId())
                                .name(e.getShift().getName()).build() : null)
                .department(e.getDepartment() != null ?
                        EmployeeResponse.RefInfo.builder()
                                .id(e.getDepartment().getId())
                                .name(e.getDepartment().getName()).build() : null)
                .designation(e.getDesignation() != null ?
                        EmployeeResponse.RefInfo.builder()
                                .id(e.getDesignation().getId())
                                .name(e.getDesignation().getName()).build() : null)
                .reportTo(e.getReportTo() != null ?
                        EmployeeResponse.ReportToInfo.builder()
                                .id(e.getReportTo().getId())
                                .employeeId(e.getReportTo().getEmployeeId())
                                .name(e.getReportTo().getName())
                                .profileImageUrl(e.getReportTo().getProfileImageUrl()).build() : null)
                .manager(e.isManager())
                // Work info
                .probationStartDate(e.getProbationStartDate())
                .probationEndDate(e.getProbationEndDate())
                .noticeStartDate(e.getNoticeStartDate())
                .noticeEndDate(e.getNoticeEndDate())
                .endDate(e.getEndDate())
                .employeeWorkStatus(e.getEmployeeWorkStatus())
                // Salary
                .salaryGroup(e.getSalaryGroup() != null ?
                        EmployeeResponse.RefInfo.builder()
                                .id(e.getSalaryGroup().getId())
                                .name(e.getSalaryGroup().getName()).build() : null)
                .annualCtc(e.getAnnualCtc())
                .monthlyBasicSalary(monthlyBasic)
                .annualBasicSalary(annualBasic)
                // Documents
                .drivingLicenseNumber(e.getDrivingLicenseNumber())
                .panNumber(e.getPanNumber())
                .voterIdNumber(e.getVoterIdNumber())
                // Bank accounts
                .documents(documents)
                // Bank accounts
                .bankAccounts(toBankAccountResponses(e.getBankAccounts()))
                // Auth
                .userId(e.getUser() != null ? e.getUser().getId() : null)
                .allowLogin(e.getUser() != null)
                // Audit
                .createdAt(e.getCreatedAt())
                .updatedAt(e.getUpdatedAt())
                .build();
    }

    public EmployeeListResponse toListResponse(Employee e) {
        // Fetch profile image download URL if exists
        String profileImageUrl = documentRepository
                .findByEmployeeIdAndDocumentType(e.getId(), "PROFILE_IMAGE")
                .map(doc -> "/api/v1/employees/" + e.getId()
                        + "/documents/PROFILE_IMAGE/download")
                .orElse(null);

        return EmployeeListResponse.builder()
                .id(e.getId())
                .employeeId(e.getEmployeeId())
                .name(e.getName())
                .designation(e.getDesignation() != null ? e.getDesignation().getName() : null)
                .location(e.getLocation() != null ? e.getLocation().getName() : null)
                .workingEmail(e.getWorkingEmail())
                .department(e.getDepartment() != null ? e.getDepartment().getName() : null)
                .reportTo(e.getReportTo() != null ? e.getReportTo().getName() : null)
                .joiningDate(e.getJoiningDate())
                .status(e.getStatus())
                .profileImageUrl(profileImageUrl)
                .manager(e.isManager())
                .build();
    }


    private DocumentMetaResponse toDocumentMeta(EmployeeDocument doc, Long employeeId) {
        DocumentMetaResponse response = new DocumentMetaResponse(
                doc.getId(),
                doc.getDocumentType(),
                doc.getFileName(),
                doc.getContentType(),
                doc.getFileSize(),
                doc.getCreatedAt()
        );
        response.setDownloadUrl(
                "/api/v1/employees/" + employeeId
                        + "/documents/" + doc.getDocumentType() + "/download");
        return response;
    }

    private List<EmployeeResponse.BankAccountResponse> toBankAccountResponses(List<BankAccount> accounts) {
        if (accounts == null) return Collections.emptyList();
        return accounts.stream()
                .map(b -> EmployeeResponse.BankAccountResponse.builder()
                        .id(b.getId())
                        .accountType(b.getAccountType())
                        .accountHolderName(b.getAccountHolderName())
                        .accountNumber(b.getAccountNumber())
                        .ifscCode(b.getIfscCode())
                        .primary(b.isPrimary())
                        .build())
                .collect(Collectors.toList());
    }
}

