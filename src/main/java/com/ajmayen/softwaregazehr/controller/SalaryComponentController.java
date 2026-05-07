package com.ajmayen.softwaregazehr.controller;

import com.ajmayen.softwaregazehr.dto.ApiResponse;
import com.ajmayen.softwaregazehr.dto.PayrollDtos;
import com.ajmayen.softwaregazehr.service.PayrollService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/salary-components")
@RequiredArgsConstructor
@Tag(name = "Salary Components", description = "Payroll earnings, deductions, taxes and employer contributions")
@SecurityRequirement(name = "bearerAuth")
public class SalaryComponentController {

    private final PayrollService payrollService;

    @GetMapping
    @Operation(summary = "List salary components")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<List<PayrollDtos.SalaryComponentResponse>>> getSalaryComponents(
            @RequestParam(required = false) Long salaryGroupId) {
        return ResponseEntity.ok(ApiResponse.success(payrollService.getSalaryComponents(salaryGroupId)));
    }

    @PostMapping
    @Operation(summary = "Create a global salary component")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PayrollDtos.SalaryComponentResponse>> createSalaryComponent(
            @Valid @RequestBody PayrollDtos.SalaryComponentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Salary component created",
                        payrollService.createGlobalSalaryComponent(request)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a salary component")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PayrollDtos.SalaryComponentResponse>> updateSalaryComponent(
            @PathVariable Long id,
            @Valid @RequestBody PayrollDtos.SalaryComponentRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Salary component updated",
                payrollService.updateSalaryComponent(id, request)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a salary component")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteSalaryComponent(@PathVariable Long id) {
        payrollService.deleteSalaryComponent(id);
        return ResponseEntity.ok(ApiResponse.success("Salary component deleted", null));
    }
}
