package com.ajmayen.softwaregazehr.controller;

import com.ajmayen.softwaregazehr.dto.ApiResponse;
import com.ajmayen.softwaregazehr.dto.PayrollDtos;
import com.ajmayen.softwaregazehr.service.PayrollService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@Tag(name = "Payslips", description = "View and download generated payslips")
@SecurityRequirement(name = "bearerAuth")
public class PayslipController {

    private final PayrollService payrollService;

    @GetMapping("/employees/{id}/payslips")
    @Operation(summary = "List payslips for an employee")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<List<PayrollDtos.EmployeePayrollResponse>>> getEmployeePayslips(
            @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(payrollService.getPayslipsByEmployee(id)));
    }

    @GetMapping("/payslips/{id}")
    @Operation(summary = "Get a payslip")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<PayrollDtos.EmployeePayrollResponse>> getPayslip(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(payrollService.getPayslip(id)));
    }

    @GetMapping("/my-profile/payslips")
    @Operation(summary = "List my payslips")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'EMPLOYEE')")
    public ResponseEntity<ApiResponse<List<PayrollDtos.EmployeePayrollResponse>>> getMyPayslips() {
        return ResponseEntity.ok(ApiResponse.success(payrollService.getMyPayslips()));
    }

    @GetMapping("/payslips/{id}/download")
    @Operation(summary = "Download a payslip as PDF")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<byte[]> downloadPayslip(@PathVariable Long id) {
        byte[] pdf = payrollService.downloadPayslip(id);
        return pdfResponse(id, pdf);
    }

    @GetMapping("/my-profile/payslips/{id}/download")
    @Operation(summary = "Download my payslip as PDF")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'EMPLOYEE')")
    public ResponseEntity<byte[]> downloadMyPayslip(@PathVariable Long id) {
        byte[] pdf = payrollService.downloadMyPayslip(id);
        return pdfResponse(id, pdf);
    }

    private ResponseEntity<byte[]> pdfResponse(Long id, byte[] pdf) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"payslip-" + id + ".pdf\"")
                .header(HttpHeaders.CONTENT_LENGTH, String.valueOf(pdf.length))
                .body(pdf);
    }
}
