package com.ajmayen.softwaregazehr.controller;

import com.ajmayen.softwaregazehr.dto.ApiResponse;
import com.ajmayen.softwaregazehr.dto.LookupRequest;
import com.ajmayen.softwaregazehr.model.*;
import com.ajmayen.softwaregazehr.service.LookupService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasRole('ADMIN')")
public class LookupController {

    private final LookupService lookupService;

    // ── Departments ───────────────────────────────────────────────────────────

    @GetMapping("/departments")
    @Tag(name = "Departments")
    @Operation(summary = "List all departments")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','EMPLOYEE')")
    public ResponseEntity<ApiResponse<List<Department>>> getDepartments() {
        return ResponseEntity.ok(ApiResponse.success(lookupService.getAllDepartments()));
    }

    @PostMapping("/departments")
    @Tag(name = "Departments")
    @Operation(summary = "Create a department")
    public ResponseEntity<ApiResponse<Department>> createDepartment(
            @Valid @RequestBody LookupRequest.DepartmentRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Department created", lookupService.createDepartment(req)));
    }

    @PutMapping("/departments/{id}")
    @Tag(name = "Departments")
    @Operation(summary = "Update a department")
    public ResponseEntity<ApiResponse<Department>> updateDepartment(
            @PathVariable Long id, @Valid @RequestBody LookupRequest.DepartmentRequest req) {
        return ResponseEntity.ok(
                ApiResponse.success("Department updated", lookupService.updateDepartment(id, req)));
    }

    @DeleteMapping("/departments/{id}")
    @Tag(name = "Departments")
    @Operation(summary = "Delete a department")
    public ResponseEntity<ApiResponse<Void>> deleteDepartment(@PathVariable Long id) {
        lookupService.deleteDepartment(id);
        return ResponseEntity.ok(ApiResponse.success("Department deleted", null));
    }

    // ── Designations ──────────────────────────────────────────────────────────

    @GetMapping("/designations")
    @Tag(name = "Designations")
    @Operation(summary = "List designations (optionally filtered by departmentId)")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','EMPLOYEE')")
    public ResponseEntity<ApiResponse<List<Designation>>> getDesignations(
            @RequestParam(required = false) Long departmentId) {
        return ResponseEntity.ok(
                ApiResponse.success(lookupService.getAllDesignations(departmentId)));
    }

    @PostMapping("/designations")
    @Tag(name = "Designations")
    @Operation(summary = "Create a designation")
    public ResponseEntity<ApiResponse<Designation>> createDesignation(
            @Valid @RequestBody LookupRequest.DesignationRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Designation created",
                        lookupService.createDesignation(req)));
    }

    @PutMapping("/designations/{id}")
    @Tag(name = "Designations")
    @Operation(summary = "Update a designation")
    public ResponseEntity<ApiResponse<Designation>> updateDesignation(
            @PathVariable Long id, @Valid @RequestBody LookupRequest.DesignationRequest req) {
        return ResponseEntity.ok(
                ApiResponse.success("Designation updated",
                        lookupService.updateDesignation(id, req)));
    }

    @DeleteMapping("/designations/{id}")
    @Tag(name = "Designations")
    @Operation(summary = "Delete a designation")
    public ResponseEntity<ApiResponse<Void>> deleteDesignation(@PathVariable Long id) {
        lookupService.deleteDesignation(id);
        return ResponseEntity.ok(ApiResponse.success("Designation deleted", null));
    }

    // ── Shifts ────────────────────────────────────────────────────────────────

    @GetMapping("/shifts")
    @Tag(name = "Shifts")
    @Operation(summary = "List all shifts")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','EMPLOYEE')")
    public ResponseEntity<ApiResponse<List<Shift>>> getShifts() {
        return ResponseEntity.ok(ApiResponse.success(lookupService.getAllShifts()));
    }

    @PostMapping("/shifts")
    @Tag(name = "Shifts")
    @Operation(summary = "Create a shift")
    public ResponseEntity<ApiResponse<Shift>> createShift(
            @Valid @RequestBody LookupRequest.ShiftRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Shift created", lookupService.createShift(req)));
    }

    @PutMapping("/shifts/{id}")
    @Tag(name = "Shifts")
    @Operation(summary = "Update a shift")
    public ResponseEntity<ApiResponse<Shift>> updateShift(
            @PathVariable Long id, @Valid @RequestBody LookupRequest.ShiftRequest req) {
        return ResponseEntity.ok(
                ApiResponse.success("Shift updated", lookupService.updateShift(id, req)));
    }

    @DeleteMapping("/shifts/{id}")
    @Tag(name = "Shifts")
    @Operation(summary = "Delete a shift")
    public ResponseEntity<ApiResponse<Void>> deleteShift(@PathVariable Long id) {
        lookupService.deleteShift(id);
        return ResponseEntity.ok(ApiResponse.success("Shift deleted", null));
    }

    // ── Locations ─────────────────────────────────────────────────────────────

    @GetMapping("/locations")
    @Tag(name = "Locations")
    @Operation(summary = "List all locations")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','EMPLOYEE')")
    public ResponseEntity<ApiResponse<List<Location>>> getLocations() {
        return ResponseEntity.ok(ApiResponse.success(lookupService.getAllLocations()));
    }

    @PostMapping("/locations")
    @Tag(name = "Locations")
    @Operation(summary = "Create a location")
    public ResponseEntity<ApiResponse<Location>> createLocation(
            @Valid @RequestBody LookupRequest.LocationRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Location created", lookupService.createLocation(req)));
    }

    @PutMapping("/locations/{id}")
    @Tag(name = "Locations")
    @Operation(summary = "Update a location")
    public ResponseEntity<ApiResponse<Location>> updateLocation(
            @PathVariable Long id, @Valid @RequestBody LookupRequest.LocationRequest req) {
        return ResponseEntity.ok(
                ApiResponse.success("Location updated", lookupService.updateLocation(id, req)));
    }

    @DeleteMapping("/locations/{id}")
    @Tag(name = "Locations")
    @Operation(summary = "Delete a location")
    public ResponseEntity<ApiResponse<Void>> deleteLocation(@PathVariable Long id) {
        lookupService.deleteLocation(id);
        return ResponseEntity.ok(ApiResponse.success("Location deleted", null));
    }

    // ── Salary Groups ─────────────────────────────────────────────────────────

    @GetMapping("/salary-groups")
    @Tag(name = "Salary Groups")
    @Operation(summary = "List all salary groups")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ResponseEntity<ApiResponse<List<SalaryGroup>>> getSalaryGroups() {
        return ResponseEntity.ok(ApiResponse.success(lookupService.getAllSalaryGroups()));
    }

    @PostMapping("/salary-groups")
    @Tag(name = "Salary Groups")
    @Operation(summary = "Create a salary group")
    public ResponseEntity<ApiResponse<SalaryGroup>> createSalaryGroup(
            @Valid @RequestBody LookupRequest.SalaryGroupRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Salary group created",
                        lookupService.createSalaryGroup(req)));
    }

    @PutMapping("/salary-groups/{id}")
    @Tag(name = "Salary Groups")
    @Operation(summary = "Update a salary group")
    public ResponseEntity<ApiResponse<SalaryGroup>> updateSalaryGroup(
            @PathVariable Long id, @Valid @RequestBody LookupRequest.SalaryGroupRequest req) {
        return ResponseEntity.ok(
                ApiResponse.success("Salary group updated",
                        lookupService.updateSalaryGroup(id, req)));
    }

    @DeleteMapping("/salary-groups/{id}")
    @Tag(name = "Salary Groups")
    @Operation(summary = "Delete a salary group")
    public ResponseEntity<ApiResponse<Void>> deleteSalaryGroup(@PathVariable Long id) {
        lookupService.deleteSalaryGroup(id);
        return ResponseEntity.ok(ApiResponse.success("Salary group deleted", null));
    }

}
