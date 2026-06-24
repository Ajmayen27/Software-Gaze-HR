package com.ajmayen.softwaregazehr.controller;

import com.ajmayen.softwaregazehr.dto.*;
import com.ajmayen.softwaregazehr.customException.BadRequestException;
import com.ajmayen.softwaregazehr.model.Expense;
import com.ajmayen.softwaregazehr.model.ExpenseTag;
import com.ajmayen.softwaregazehr.service.ExpenseService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

@RestController
@RequestMapping("/expenses")
@RequiredArgsConstructor
@Tag(name = "Expenses", description = "Admin-only expense management and reports")
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasRole('ADMIN')")
public class ExpenseController {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id", "date", "amount", "billType", "tag", "createdAt", "updatedAt"
    );

    private final ExpenseService expenseService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Create expense with optional transaction slip")
    public ResponseEntity<ApiResponse<ExpenseResponse>> createExpense(
            @RequestParam(required = false) String billType,
            @RequestParam(required = false) BigDecimal amount,
            @RequestParam(required = false) String comment,
            @RequestParam(required = false) ExpenseTag tag,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @Parameter(hidden = true) @RequestPart(value = "request", required = false) String requestJson,
            @Parameter(hidden = true) @RequestPart(value = "expense", required = false) String expenseJson,
            @RequestPart(value = "file", required = false) MultipartFile file) {
        ExpenseRequest request = buildMultipartExpenseRequest(
                billType, amount, comment, tag, date, requestJson, expenseJson
        );
        ExpenseResponse created = expenseService.createExpense(request, file);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Expense created successfully", created));
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Create expense without transaction slip")
    public ResponseEntity<ApiResponse<ExpenseResponse>> createExpenseJson(
            @Valid @RequestBody ExpenseRequest request) {
        ExpenseResponse created = expenseService.createExpense(request, null);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Expense created successfully", created));
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Update expense with optional transaction slip replacement")
    public ResponseEntity<ApiResponse<ExpenseResponse>> updateExpense(
            @PathVariable Long id,
            @RequestParam(required = false) String billType,
            @RequestParam(required = false) BigDecimal amount,
            @RequestParam(required = false) String comment,
            @RequestParam(required = false) ExpenseTag tag,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @Parameter(hidden = true) @RequestPart(value = "request", required = false) String requestJson,
            @Parameter(hidden = true) @RequestPart(value = "expense", required = false) String expenseJson,
            @RequestPart(value = "file", required = false) MultipartFile file) {
        ExpenseRequest request = buildMultipartExpenseRequest(
                billType, amount, comment, tag, date, requestJson, expenseJson
        );
        ExpenseResponse updated = expenseService.updateExpense(id, request, file);
        return ResponseEntity.ok(ApiResponse.success("Expense updated successfully", updated));
    }

    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Update expense without replacing transaction slip")
    public ResponseEntity<ApiResponse<ExpenseResponse>> updateExpenseJson(
            @PathVariable Long id,
            @Valid @RequestBody ExpenseRequest request) {
        ExpenseResponse updated = expenseService.updateExpense(id, request, null);
        return ResponseEntity.ok(ApiResponse.success("Expense updated successfully", updated));
    }

    @GetMapping
    @Operation(summary = "Get paginated expenses with optional date, tag and bill type filters")
    public ResponseEntity<ApiResponse<ApiResponse.PageData<ExpenseResponse>>> getExpenses(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) String billType,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "date") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        String safeSortBy = ALLOWED_SORT_FIELDS.contains(sortBy) ? sortBy : "date";
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.max(size, 1), Sort.by(direction, safeSortBy));
        Page<ExpenseResponse> expenses = expenseService.getExpenses(startDate, endDate, tag, billType, pageable);
        return ResponseEntity.ok(ApiResponse.success(ApiResponse.PageData.of(expenses)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get expense details by ID")
    public ResponseEntity<ApiResponse<ExpenseResponse>> getExpense(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(expenseService.getExpense(id)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete expense")
    public ResponseEntity<ApiResponse<Void>> deleteExpense(@PathVariable Long id) {
        expenseService.deleteExpense(id);
        return ResponseEntity.ok(ApiResponse.success("Expense deleted successfully", null));
    }

    @GetMapping("/{id}/slip")
    @Operation(summary = "Download or view expense transaction slip")
    public ResponseEntity<byte[]> downloadExpenseSlip(@PathVariable Long id) {
        Expense expense = expenseService.getExpenseSlip(id);
        String contentType = expense.getImageType() == null ? MediaType.APPLICATION_OCTET_STREAM_VALUE : expense.getImageType();
        String fileName = expense.getFileName() == null ? "expense-slip-" + id : expense.getFileName();
        long fileSize = expense.getFileSize() == null ? expense.getScreenshot().length : expense.getFileSize();

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + fileName + "\"")
                .header(HttpHeaders.CONTENT_LENGTH, String.valueOf(fileSize))
                .body(expense.getScreenshot());
    }

    @DeleteMapping("/{id}/slip")
    @Operation(summary = "Delete only the transaction slip from an expense")
    public ResponseEntity<ApiResponse<Void>> deleteExpenseSlip(@PathVariable Long id) {
        expenseService.deleteExpenseSlip(id);
        return ResponseEntity.ok(ApiResponse.success("Expense slip deleted successfully", null));
    }

    @GetMapping("/summary")
    @Operation(summary = "Get expense summary for an optional date range, tag and bill type")
    public ResponseEntity<ApiResponse<ExpenseSummaryResponse>> getSummary(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) String billType) {
        ExpenseSummaryResponse summary = expenseService.getSummary(startDate, endDate, tag, billType);
        return ResponseEntity.ok(ApiResponse.success(summary));
    }

    @GetMapping("/summary/current-month")
    @Operation(summary = "Get current month expense summary")
    public ResponseEntity<ApiResponse<ExpenseSummaryResponse>> getCurrentMonthSummary(
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) String billType) {
        return ResponseEntity.ok(ApiResponse.success(expenseService.getCurrentMonthSummary(tag, billType)));
    }

    @GetMapping("/summary/current-year")
    @Operation(summary = "Get current year expense summary")
    public ResponseEntity<ApiResponse<ExpenseSummaryResponse>> getCurrentYearSummary(
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) String billType) {
        return ResponseEntity.ok(ApiResponse.success(expenseService.getCurrentYearSummary(tag, billType)));
    }

    @GetMapping("/reports/current-month")
    @Operation(summary = "Export current month expense report as PDF")
    public ResponseEntity<byte[]> exportCurrentMonthReport(
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) String billType) {
        return buildFileResponse(expenseService.exportCurrentMonthReport(tag, billType));
    }

    @GetMapping("/reports/current-year")
    @Operation(summary = "Export current year expense report as PDF")
    public ResponseEntity<byte[]> exportCurrentYearReport(
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) String billType) {
        return buildFileResponse(expenseService.exportCurrentYearReport(tag, billType));
    }

    @GetMapping("/reports/yearly")
    @Operation(summary = "Export yearly expense report as PDF")
    public ResponseEntity<byte[]> exportYearlyReport(
            @RequestParam int year,
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) String billType) {
        return buildFileResponse(expenseService.exportYearlyReport(year, tag, billType));
    }

    @GetMapping("/reports/monthly")
    @Operation(summary = "Export monthly expense report as PDF")
    public ResponseEntity<byte[]> exportMonthlyReport(
            @RequestParam int year,
            @RequestParam int month,
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) String billType) {
        return buildFileResponse(expenseService.exportMonthlyReport(year, month, tag, billType));
    }

    @GetMapping("/reports/daily")
    @Operation(summary = "Export daily expense report as PDF")
    public ResponseEntity<byte[]> exportDailyReport(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) String billType) {
        return buildFileResponse(expenseService.exportDailyReport(date, tag, billType));
    }

    @GetMapping("/reports/range")
    @Operation(summary = "Export custom date-range expense report as PDF")
    public ResponseEntity<byte[]> exportDateRangeReport(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) String billType) {
        return buildFileResponse(expenseService.exportDateRangeReport(startDate, endDate, tag, billType));
    }

    private ResponseEntity<byte[]> buildFileResponse(ExpenseReportFile file) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + file.fileName() + "\"")
                .header(HttpHeaders.CONTENT_LENGTH, String.valueOf(file.content().length))
                .body(file.content());
    }

    private ExpenseRequest buildMultipartExpenseRequest(String billType,
                                                        BigDecimal amount,
                                                        String comment,
                                                        ExpenseTag tag,
                                                        LocalDate date,
                                                        String requestJson,
                                                        String expenseJson) {
        String json = firstNonBlank(requestJson, expenseJson);
        if (json != null) {
            ObjectMapper mapper = new ObjectMapper();
            mapper.registerModule(new JavaTimeModule());
            try {
                return mapper.readValue(json, ExpenseRequest.class);
            } catch (JsonProcessingException ex) {
                throw new BadRequestException("Invalid expense request JSON");
            }
        }

        ExpenseRequest request = new ExpenseRequest();
        request.setBillType(billType);
        request.setAmount(amount);
        request.setComment(comment);
        request.setTag(tag);
        request.setDate(date);
        return request;
    }

    private String firstNonBlank(String first, String second) {
        if (first != null && !first.isBlank()) {
            return first;
        }
        if (second != null && !second.isBlank()) {
            return second;
        }
        return null;
    }
}
