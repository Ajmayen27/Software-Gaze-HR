package com.ajmayen.softwaregazehr.service;

import com.ajmayen.softwaregazehr.customException.BadRequestException;
import com.ajmayen.softwaregazehr.customException.ResourceNotFoundException;
import com.ajmayen.softwaregazehr.dto.ExpenseReportFile;
import com.ajmayen.softwaregazehr.dto.ExpenseRequest;
import com.ajmayen.softwaregazehr.dto.ExpenseResponse;
import com.ajmayen.softwaregazehr.dto.ExpenseSummaryResponse;
import com.ajmayen.softwaregazehr.model.Expense;
import com.ajmayen.softwaregazehr.model.ExpenseTag;
import com.ajmayen.softwaregazehr.repository.ExpenseRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import jakarta.persistence.criteria.Predicate;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
@PreAuthorize("hasRole('ADMIN')")
public class ExpenseServiceImpl implements ExpenseService{
    private static final Set<String> ALLOWED_SLIP_TYPES = Set.of(
            "image/jpeg", "image/jpg", "image/png", "image/webp", "application/pdf"
    );
    private static final long MAX_SLIP_SIZE = 10 * 1024 * 1024; // 10MB

    private final ExpenseRepository expenseRepository;
    private final ExpenseReportService expenseReportService;

    @Override
    @Transactional
    public ExpenseResponse createExpense(ExpenseRequest request, MultipartFile file) {
        validateExpenseRequest(request);
        Expense expense = Expense.builder()
                .billType(cleanRequiredText(request.getBillType(), "Bill type"))
                .amount(request.getAmount())
                .comment(cleanOptionalText(request.getComment()))
                .tag(request.getTag())
                .date(request.getDate())
                .build();

        attachSlipIfPresent(expense, file);
        Expense saved = expenseRepository.save(expense);
        log.info("Created expense id={} amount={} date={}", saved.getId(), saved.getAmount(), saved.getDate());
        return toResponse(saved);
    }

    @Override
    @Transactional
    public ExpenseResponse updateExpense(Long id, ExpenseRequest request, MultipartFile file) {
        validateExpenseRequest(request);
        Expense expense = findExpense(id);
        expense.setBillType(cleanRequiredText(request.getBillType(), "Bill type"));
        expense.setAmount(request.getAmount());
        expense.setComment(cleanOptionalText(request.getComment()));
        expense.setTag(request.getTag());
        expense.setDate(request.getDate());

        attachSlipIfPresent(expense, file);
        Expense saved = expenseRepository.save(expense);
        log.info("Updated expense id={}", saved.getId());
        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public ExpenseResponse getExpense(Long id) {
        return toResponse(findExpense(id));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ExpenseResponse> getExpenses(LocalDate startDate,
                                             LocalDate endDate,
                                             String tag,
                                             String billType,
                                             Pageable pageable) {
        validateDateRange(startDate, endDate);
        ExpenseTag tagFilter = parseTagFilter(tag);
        String billTypeFilter = nullIfBlank(billType);

        return expenseRepository.findAll(
                buildExpenseSpecification(startDate, endDate, tagFilter, billTypeFilter),
                pageable
        ).map(this::toResponse);
    }

    @Override
    @Transactional
    public void deleteExpense(Long id) {
        Expense expense = findExpense(id);
        expenseRepository.delete(expense);
        log.info("Deleted expense id={}", id);
    }

    @Override
    @Transactional(readOnly = true)
    public Expense getExpenseSlip(Long id) {
        Expense expense = findExpense(id);
        if (expense.getScreenshot() == null || expense.getScreenshot().length == 0) {
            throw new ResourceNotFoundException("Expense slip", id);
        }
        return expense;
    }

    @Override
    @Transactional
    public void deleteExpenseSlip(Long id) {
        Expense expense = findExpense(id);
        expense.setScreenshot(null);
        expense.setImageType(null);
        expense.setFileName(null);
        expense.setFileSize(null);
        expenseRepository.save(expense);
        log.info("Deleted expense slip for expense id={}", id);
    }

    @Override
    @Transactional(readOnly = true)
    public ExpenseSummaryResponse getSummary(LocalDate startDate,
                                             LocalDate endDate,
                                             String tag,
                                             String billType) {
        validateDateRange(startDate, endDate);
        List<Expense> expenses = findExpensesForReport(startDate, endDate, tag, billType);

        BigDecimal totalAmount = expenses.stream()
                .map(Expense::getAmount)
                .filter(amount -> amount != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return ExpenseSummaryResponse.builder()
                .startDate(startDate)
                .endDate(endDate)
                .tag(nullIfBlank(tag))
                .billType(nullIfBlank(billType))
                .totalRecords(expenses.size())
                .totalAmount(totalAmount)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public ExpenseSummaryResponse getCurrentMonthSummary(String tag, String billType) {
        YearMonth currentMonth = YearMonth.now();
        return getSummary(currentMonth.atDay(1), currentMonth.atEndOfMonth(), tag, billType);
    }

    @Override
    @Transactional(readOnly = true)
    public ExpenseSummaryResponse getCurrentYearSummary(String tag, String billType) {
        int currentYear = LocalDate.now().getYear();
        return getSummary(LocalDate.of(currentYear, 1, 1), LocalDate.of(currentYear, 12, 31), tag, billType);
    }

    @Override
    @Transactional(readOnly = true)
    public ExpenseReportFile exportCurrentMonthReport(String tag, String billType) {
        YearMonth currentMonth = YearMonth.now();
        return exportDateRangeReport(currentMonth.atDay(1), currentMonth.atEndOfMonth(), tag, billType,
                "Current Month Expense Report " + currentMonth);
    }

    @Override
    @Transactional(readOnly = true)
    public ExpenseReportFile exportCurrentYearReport(String tag, String billType) {
        int currentYear = LocalDate.now().getYear();
        return exportDateRangeReport(LocalDate.of(currentYear, 1, 1), LocalDate.of(currentYear, 12, 31), tag, billType,
                "Current Year Expense Report " + currentYear);
    }

    @Override
    @Transactional(readOnly = true)
    public ExpenseReportFile exportYearlyReport(int year, String tag, String billType) {
        if (year < 1900) {
            throw new BadRequestException("Invalid year: " + year);
        }
        LocalDate startDate = LocalDate.of(year, 1, 1);
        LocalDate endDate = LocalDate.of(year, 12, 31);
        return exportDateRangeReport(startDate, endDate, tag, billType,
                "Yearly Expense Report " + year);
    }

    @Override
    @Transactional(readOnly = true)
    public ExpenseReportFile exportMonthlyReport(int year, int month, String tag, String billType) {
        if (year < 1900) {
            throw new BadRequestException("Invalid year: " + year);
        }
        if (month < 1 || month > 12) {
            throw new BadRequestException("Month must be between 1 and 12");
        }
        YearMonth yearMonth = YearMonth.of(year, month);
        LocalDate startDate = yearMonth.atDay(1);
        LocalDate endDate = yearMonth.atEndOfMonth();
        return exportDateRangeReport(startDate, endDate, tag, billType,
                "Monthly Expense Report " + year + "-" + String.format("%02d", month));
    }

    @Override
    @Transactional(readOnly = true)
    public ExpenseReportFile exportDailyReport(LocalDate date, String tag, String billType) {
        if (date == null) {
            throw new BadRequestException("Date is required");
        }
        return exportDateRangeReport(date, date, tag, billType,
                "Daily Expense Report " + date);
    }

    @Override
    @Transactional(readOnly = true)
    public ExpenseReportFile exportDateRangeReport(LocalDate startDate,
                                                   LocalDate endDate,
                                                   String tag,
                                                   String billType) {
        validateDateRange(startDate, endDate);
        return exportDateRangeReport(startDate, endDate, tag, billType,
                "Expense Report " + startDate + " to " + endDate);
    }

    private ExpenseReportFile exportDateRangeReport(LocalDate startDate,
                                                    LocalDate endDate,
                                                    String tag,
                                                    String billType,
                                                    String title) {
        validateDateRange(startDate, endDate);
        List<Expense> expenses = findExpensesForReport(startDate, endDate, tag, billType);
        return expenseReportService.exportAsPdf(expenses, title, startDate, endDate);
    }

    private List<Expense> findExpensesForReport(LocalDate startDate,
                                                LocalDate endDate,
                                                String tag,
                                                String billType) {
        ExpenseTag tagFilter = parseTagFilter(tag);
        String billTypeFilter = nullIfBlank(billType);
        Sort sort = Sort.by(Sort.Order.asc("date"), Sort.Order.asc("id"));
        return expenseRepository.findAll(
                buildExpenseSpecification(startDate, endDate, tagFilter, billTypeFilter),
                sort
        );
    }

    private Specification<Expense> buildExpenseSpecification(LocalDate startDate,
                                                             LocalDate endDate,
                                                             ExpenseTag tag,
                                                             String billType) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (startDate != null) {
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("date"), startDate));
            }
            if (endDate != null) {
                predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("date"), endDate));
            }
            if (tag != null) {
                predicates.add(criteriaBuilder.equal(root.get("tag"), tag));
            }
            if (billType != null) {
                predicates.add(criteriaBuilder.equal(
                        criteriaBuilder.lower(root.get("billType")),
                        billType.toLowerCase()
                ));
            }
            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }

    private Expense findExpense(Long id) {
        return expenseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Expense", id));
    }

    private void attachSlipIfPresent(Expense expense, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return;
        }

        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_SLIP_TYPES.contains(contentType.toLowerCase())) {
            throw new BadRequestException("Invalid slip file type. Allowed: JPEG, PNG, WEBP, PDF");
        }

        if (file.getSize() > MAX_SLIP_SIZE) {
            throw new BadRequestException("Expense slip exceeds 10MB limit");
        }

        try {
            expense.setScreenshot(file.getBytes());
            expense.setImageType(contentType);
            expense.setFileName(file.getOriginalFilename() == null || file.getOriginalFilename().isBlank()
                    ? "expense-slip" : file.getOriginalFilename());
            expense.setFileSize(file.getSize());
        } catch (IOException ex) {
            throw new BadRequestException("Failed to read uploaded expense slip: " + ex.getMessage());
        }
    }

    private ExpenseResponse toResponse(Expense expense) {
        boolean hasSlip = expense.getScreenshot() != null && expense.getScreenshot().length > 0;
        return ExpenseResponse.builder()
                .id(expense.getId())
                .billType(expense.getBillType())
                .amount(expense.getAmount())
                .comment(expense.getComment())
                .tag(expense.getTag())
                .date(expense.getDate())
                .hasSlip(hasSlip)
                .imageType(expense.getImageType())
                .fileName(expense.getFileName())
                .fileSize(expense.getFileSize())
                .slipDownloadUrl(hasSlip ? "/api/v1/expenses/" + expense.getId() + "/slip" : null)
                .createdAt(expense.getCreatedAt())
                .updatedAt(expense.getUpdatedAt())
                .build();
    }

    private String cleanRequiredText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException(fieldName + " is required");
        }
        return value.trim();
    }

    private String cleanOptionalText(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String nullIfBlank(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private ExpenseTag parseTagFilter(String value) {
        String cleaned = nullIfBlank(value);
        if (cleaned == null) {
            return null;
        }
        for (ExpenseTag tag : ExpenseTag.values()) {
            if (tag.name().equalsIgnoreCase(cleaned)) {
                return tag;
            }
        }
        throw new BadRequestException("Invalid expense tag: " + value);
    }

    private void validateExpenseRequest(ExpenseRequest request) {
        if (request == null) {
            throw new BadRequestException("Expense request is required");
        }
        cleanRequiredText(request.getBillType(), "Bill type");
        if (request.getAmount() == null || request.getAmount().signum() <= 0) {
            throw new BadRequestException("Amount must be greater than zero");
        }
        if (request.getDate() == null) {
            throw new BadRequestException("Expense date is required");
        }
    }

    private void validateDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new BadRequestException("startDate cannot be after endDate");
        }
    }
}
