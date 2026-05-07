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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/salary-groups")
@RequiredArgsConstructor
@Tag(name = "Salary Group Components", description = "Assign salary components to salary groups")
@SecurityRequirement(name = "bearerAuth")
public class SalaryGroupComponentController {

    private final PayrollService payrollService;

    @GetMapping("/{id}/components")
    @Operation(summary = "List components assigned to a salary group")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<List<PayrollDtos.SalaryComponentResponse>>> getSalaryGroupComponents(
            @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(payrollService.getSalaryComponents(id)));
    }

    @PostMapping("/{id}/components")
    @Operation(summary = "Create a component for a salary group")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PayrollDtos.SalaryComponentResponse>> createSalaryGroupComponent(
            @PathVariable Long id,
            @Valid @RequestBody PayrollDtos.SalaryComponentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Salary group component created",
                        payrollService.createSalaryGroupComponent(id, request)));
    }
}
