package com.ajmayen.softwaregazehr.service;

import com.ajmayen.softwaregazehr.dto.ExpenseReportFile;
import com.ajmayen.softwaregazehr.dto.ExpenseRequest;
import com.ajmayen.softwaregazehr.dto.ExpenseResponse;
import com.ajmayen.softwaregazehr.dto.ExpenseSummaryResponse;
import com.ajmayen.softwaregazehr.model.Expense;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;

public interface ExpenseService {

    ExpenseResponse createExpense(ExpenseRequest request, MultipartFile file);

    ExpenseResponse updateExpense(Long id, ExpenseRequest request, MultipartFile file);

    ExpenseResponse getExpense(Long id);

    Page<ExpenseResponse> getExpenses(LocalDate startDate,
                                      LocalDate endDate,
                                      String tag,
                                      String billType,
                                      Pageable pageable);

    void deleteExpense(Long id);

    Expense getExpenseSlip(Long id);

    void deleteExpenseSlip(Long id);

    ExpenseSummaryResponse getSummary(LocalDate startDate,
                                      LocalDate endDate,
                                      String tag,
                                      String billType);

    ExpenseSummaryResponse getCurrentMonthSummary(String tag, String billType);

    ExpenseSummaryResponse getCurrentYearSummary(String tag, String billType);

    ExpenseReportFile exportCurrentMonthReport(String tag, String billType);

    ExpenseReportFile exportCurrentYearReport(String tag, String billType);

    ExpenseReportFile exportYearlyReport(int year, String tag, String billType);

    ExpenseReportFile exportMonthlyReport(int year, int month, String tag, String billType);

    ExpenseReportFile exportDailyReport(LocalDate date, String tag, String billType);

    ExpenseReportFile exportDateRangeReport(LocalDate startDate, LocalDate endDate, String tag, String billType);
}
