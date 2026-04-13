package com.ajmayen.softwaregazehr.controller;

import com.ajmayen.softwaregazehr.dto.*;
import com.ajmayen.softwaregazehr.model.EmployeeDocument;
import com.ajmayen.softwaregazehr.model.EmployeeStatus;
import com.ajmayen.softwaregazehr.service.EmployeeDocumentService;
import com.ajmayen.softwaregazehr.service.EmployeeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.data.domain.Sort.Direction;//// ← added this
import org.springframework.data.domain.Sort;

import java.util.List;


@RestController
@RequestMapping("/employees")
@RequiredArgsConstructor
@Tag(name = "Employees", description = "Full employee lifecycle management")
@SecurityRequirement(name = "bearerAuth")
public class EmployeeController {

    private final EmployeeService employeeService;
    private final EmployeeDocumentService documentService;

    // ── LIST ──────────────────────────────────────────────────────────────────

    @GetMapping
    @Operation(summary = "Get paginated employee list with filters")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<ApiResponse.PageData<EmployeeListResponse>>> getAllEmployees(
            @Parameter(description = "Filter by status: ACTIVE or INACTIVE")
            @RequestParam(required = false) EmployeeStatus status,
            @RequestParam(required = false) Long locationId,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long designationId,
            @RequestParam(required = false) Long shiftId,
            @Parameter(description = "Search by name, email, phone or employeeId")
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir
    ) {
        String safeSortBy = (sortBy != null && !sortBy.isBlank()) ? sortBy : "id";
        Direction direction = "asc".equalsIgnoreCase(sortDir)
                ? Direction.ASC
                : Direction.DESC;
        Sort sort = Sort.by(direction, safeSortBy);
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.max(size, 1));

        Page<EmployeeListResponse> result = employeeService.getAllEmployees(
                status, locationId, departmentId, designationId, shiftId, search, pageable);

        return ResponseEntity.ok(
                ApiResponse.success(ApiResponse.PageData.of(result)));
    }

    // ── GET ONE ───────────────────────────────────────────────────────────────

    @GetMapping("/{id}")
    @Operation(summary = "Get full employee details by database ID")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'EMPLOYEE')")
    public ResponseEntity<ApiResponse<EmployeeResponse>> getEmployeeById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(employeeService.getEmployeeById(id)));
    }

    @GetMapping("/by-employee-id/{employeeId}")
    @Operation(summary = "Get employee by HR employee ID (e.g. emp-0001)")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<EmployeeResponse>> getByEmployeeId(
            @PathVariable String employeeId) {
        return ResponseEntity.ok(
                ApiResponse.success(employeeService.getEmployeeByEmployeeId(employeeId)));
    }

    @GetMapping("/next-employee-id")
    @Operation(summary = "Get the next auto-generated employee ID")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<String>> getNextEmployeeId() {
        return ResponseEntity.ok(
                ApiResponse.success(employeeService.generateNextEmployeeId()));
    }

    // ── CREATE ────────────────────────────────────────────────────────────────

    @PostMapping
    @Operation(summary = "Create a new employee (all 6 tabs in one request)")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<EmployeeResponse>> createEmployee(
            @Valid @RequestBody EmployeeRequest request) {
        EmployeeResponse created = employeeService.createEmployee(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Employee created successfully", created));
    }

    // ── UPDATE ────────────────────────────────────────────────────────────────

    @PutMapping("/{id}")
    @Operation(summary = "Update all employee fields")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<EmployeeResponse>> updateEmployee(
            @PathVariable Long id,
            @Valid @RequestBody EmployeeRequest request) {
        return ResponseEntity.ok(
                ApiResponse.success("Employee updated successfully",
                        employeeService.updateEmployee(id, request)));
    }

    // ── STATUS TOGGLE ─────────────────────────────────────────────────────────

    @PatchMapping("/{id}/status")
    @Operation(summary = "Toggle employee active/inactive status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<EmployeeResponse>> toggleStatus(
            @PathVariable Long id,
            @RequestParam EmployeeStatus status) {
        return ResponseEntity.ok(
                ApiResponse.success("Status updated",
                        employeeService.toggleStatus(id, status)));
    }

    // ── DELETE ────────────────────────────────────────────────────────────────

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete an employee and their user account")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteEmployee(@PathVariable Long id) {
        employeeService.deleteEmployee(id);
        return ResponseEntity.ok(ApiResponse.success("Employee deleted successfully", null));
    }

    // ── DOCUMENT UPLOAD ───────────────────────────────────────────────────────

    @PostMapping(value = "/{id}/documents/{documentType}",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload employee document",
            description = "documentType: profile_image | driving_license | pan_card | voter_id")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<DocumentMetaResponse>> uploadDocument(
            @PathVariable Long id,
            @PathVariable String documentType,
            @RequestParam("file") MultipartFile file) {

        DocumentMetaResponse response =
                documentService.uploadDocument(id, documentType, file);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Document uploaded successfully", response));
    }




    // ── DOCUMENTS — List metadata ─────────────────────────────────────────────

    @GetMapping("/{id}/documents")
    @Operation(
            summary = "List all uploaded documents for an employee",
            description = "Returns metadata only (no binary data). " +
                    "Use the `downloadUrl` in each item to view/download the actual file."
    )
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'EMPLOYEE')")
    public ResponseEntity<ApiResponse<List<DocumentMetaResponse>>> getDocuments(
            @PathVariable Long id) {

        List<DocumentMetaResponse> docs = documentService.getDocumentsMeta(id);
        return ResponseEntity.ok(ApiResponse.success(docs));
    }

    // ── DOCUMENTS — Download ──────────────────────────────────────────────────

    @GetMapping("/{id}/documents/{documentType}/download")
    @Operation(
            summary = "Download / view a document",
            description = "Returns the raw file bytes with the correct Content-Type header. " +
                    "Images render directly in the browser; PDFs open inline."
    )
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'EMPLOYEE')")
    public ResponseEntity<byte[]> downloadDocument(
            @PathVariable Long id,
            @PathVariable String documentType) {

        EmployeeDocument document = documentService.downloadDocument(id, documentType);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(document.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + document.getFileName() + "\"")
                .header(HttpHeaders.CONTENT_LENGTH,
                        String.valueOf(document.getFileSize()))
                .body(document.getFileData());
    }

    // ── DOCUMENTS — Delete ────────────────────────────────────────────────────

    @DeleteMapping("/{id}/documents/{documentType}")
    @Operation(summary = "Delete a specific document")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteDocument(
            @PathVariable Long id,
            @PathVariable String documentType) {

        documentService.deleteDocument(id, documentType);
        return ResponseEntity.ok(
                ApiResponse.success("Document deleted successfully", null));
    }

    // ── BULK IMPORT ───────────────────────────────────────────────────────────

    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
            summary = "Bulk import employees from CSV",
            description = "CSV columns: `name, workingEmail, workingPhone, joiningDate (yyyy-MM-dd), gender`"
    )
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ApiResponse.PageData<EmployeeListResponse>>> importEmployees(
            @RequestParam("file") MultipartFile file) {

        ApiResponse.PageData<EmployeeListResponse> result =
                employeeService.importEmployees(file);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        "Imported " + result.getTotalElements() + " employees", result));
    }
    
}
