package com.ajmayen.softwaregazehr.service;

import com.ajmayen.softwaregazehr.customException.BadRequestException;
import com.ajmayen.softwaregazehr.customException.DuplicateResourceException;
import com.ajmayen.softwaregazehr.customException.ResourceNotFoundException;
import com.ajmayen.softwaregazehr.dto.PayrollDtos;
import com.ajmayen.softwaregazehr.model.Employee;
import com.ajmayen.softwaregazehr.model.EmployeePayroll;
import com.ajmayen.softwaregazehr.model.EmployeeStatus;
import com.ajmayen.softwaregazehr.model.PayrollItem;
import com.ajmayen.softwaregazehr.model.PayrollRun;
import com.ajmayen.softwaregazehr.model.PayrollRunStatus;
import com.ajmayen.softwaregazehr.model.SalaryCalculationType;
import com.ajmayen.softwaregazehr.model.SalaryComponent;
import com.ajmayen.softwaregazehr.model.SalaryComponentType;
import com.ajmayen.softwaregazehr.model.SalaryGroup;
import com.ajmayen.softwaregazehr.model.User;
import com.ajmayen.softwaregazehr.repository.EmployeePayrollRepository;
import com.ajmayen.softwaregazehr.repository.EmployeeRepository;
import com.ajmayen.softwaregazehr.repository.PayrollRunRepository;
import com.ajmayen.softwaregazehr.repository.SalaryComponentRepository;
import com.ajmayen.softwaregazehr.repository.SalaryGroupRepository;
import com.ajmayen.softwaregazehr.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class PayrollService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal TWELVE = new BigDecimal("12");
    private static final int PDF_WIDTH = 595;
    private static final int PDF_HEIGHT = 842;

    private final SalaryComponentRepository salaryComponentRepository;
    private final SalaryGroupRepository salaryGroupRepository;
    private final PayrollRunRepository payrollRunRepository;
    private final EmployeePayrollRepository employeePayrollRepository;
    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<PayrollDtos.SalaryComponentResponse> getSalaryComponents(Long salaryGroupId) {
        List<SalaryComponent> components = salaryGroupId == null
                ? salaryComponentRepository.findAll()
                : salaryComponentRepository.findBySalaryGroupIdOrderByDisplayOrderAscNameAsc(salaryGroupId);
        return components.stream().map(this::toSalaryComponentResponse).toList();
    }

    @Transactional
    public PayrollDtos.SalaryComponentResponse createGlobalSalaryComponent(PayrollDtos.SalaryComponentRequest request) {
        SalaryComponent component = buildComponent(request, null);
        return toSalaryComponentResponse(salaryComponentRepository.save(component));
    }

    @Transactional
    public PayrollDtos.SalaryComponentResponse createSalaryGroupComponent(Long salaryGroupId, PayrollDtos.SalaryComponentRequest request) {
        SalaryGroup salaryGroup = salaryGroupRepository.findById(salaryGroupId)
                .orElseThrow(() -> new ResourceNotFoundException("SalaryGroup", salaryGroupId));
        if (salaryComponentRepository.existsBySalaryGroupIdAndNameIgnoreCase(salaryGroupId, request.getName())) {
            throw new DuplicateResourceException("Salary component already exists in salary group: " + request.getName());
        }
        SalaryComponent component = buildComponent(request, salaryGroup);
        return toSalaryComponentResponse(salaryComponentRepository.save(component));
    }

    @Transactional
    public PayrollDtos.SalaryComponentResponse updateSalaryComponent(Long id, PayrollDtos.SalaryComponentRequest request) {
        SalaryComponent component = salaryComponentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("SalaryComponent", id));
        component.setName(request.getName());
        component.setDescription(request.getDescription());
        component.setType(request.getType());
        component.setCalculationType(request.getCalculationType());
        component.setValue(scale(request.getValue()));
        component.setDisplayOrder(request.getDisplayOrder() == null ? 0 : request.getDisplayOrder());
        component.setActive(request.getActive() == null || request.getActive());
        return toSalaryComponentResponse(salaryComponentRepository.save(component));
    }

    @Transactional
    public void deleteSalaryComponent(Long id) {
        if (!salaryComponentRepository.existsById(id)) {
            throw new ResourceNotFoundException("SalaryComponent", id);
        }
        salaryComponentRepository.deleteById(id);
    }

    @Transactional
    public PayrollDtos.PayrollRunResponse createPayrollRun(PayrollDtos.PayrollRunRequest request) {
        if (payrollRunRepository.existsByYearAndMonth(request.getYear(), request.getMonth())) {
            throw new DuplicateResourceException("Payroll run already exists for " + request.getMonth() + "/" + request.getYear());
        }

        PayrollRun payrollRun = PayrollRun.builder()
                .month(request.getMonth())
                .year(request.getYear())
                .notes(request.getNotes())
                .status(PayrollRunStatus.DRAFT)
                .build();
        payrollRun = payrollRunRepository.save(payrollRun);

        if (request.isProcessImmediately()) {
            payrollRun = processRunEntity(payrollRun, request.getEmployeeIds());
        }

        return toPayrollRunResponse(payrollRun);
    }

    @Transactional(readOnly = true)
    public List<PayrollDtos.PayrollRunResponse> getPayrollRuns() {
        return payrollRunRepository.findAllByOrderByYearDescMonthDesc()
                .stream()
                .map(this::toPayrollRunResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PayrollDtos.PayrollRunResponse getPayrollRun(Long id) {
        return toPayrollRunResponse(findPayrollRun(id));
    }

    @Transactional
    public PayrollDtos.PayrollRunResponse processPayrollRun(Long id, List<Long> employeeIds) {
        return toPayrollRunResponse(processRunEntity(findPayrollRun(id), employeeIds));
    }

    @Transactional
    public PayrollDtos.PayrollRunResponse approvePayrollRun(Long id) {
        PayrollRun payrollRun = findPayrollRun(id);
        if (payrollRun.getEmployeePayrolls().isEmpty()) {
            throw new BadRequestException("Payroll run must be processed before approval");
        }
        payrollRun.setStatus(PayrollRunStatus.APPROVED);
        payrollRun.setApprovedAt(LocalDateTime.now());
        payrollRun.setApprovedBy(SecurityContextHolder.getContext().getAuthentication().getName());
        return toPayrollRunResponse(payrollRunRepository.save(payrollRun));
    }

    @Transactional(readOnly = true)
    public List<PayrollDtos.EmployeePayrollResponse> getPayslipsByPayrollRun(Long payrollRunId) {
        if (!payrollRunRepository.existsById(payrollRunId)) {
            throw new ResourceNotFoundException("PayrollRun", payrollRunId);
        }
        return employeePayrollRepository.findByPayrollRunIdOrderByEmployeeNameAsc(payrollRunId)
                .stream()
                .map(this::toEmployeePayrollResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PayrollDtos.EmployeePayrollResponse> getPayslipsByEmployee(Long employeeId) {
        if (!employeeRepository.existsById(employeeId)) {
            throw new ResourceNotFoundException("Employee", employeeId);
        }
        return employeePayrollRepository.findByEmployeeIdOrderByPayrollRunYearDescPayrollRunMonthDesc(employeeId)
                .stream()
                .map(this::toEmployeePayrollResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PayrollDtos.EmployeePayrollResponse> getMyPayslips() {
        Employee employee = getCurrentEmployee();
        return getPayslipsByEmployee(employee.getId());
    }

    @Transactional(readOnly = true)
    public PayrollDtos.EmployeePayrollResponse getPayslip(Long payslipId) {
        return toEmployeePayrollResponse(findPayslip(payslipId));
    }

    @Transactional(readOnly = true)
    public byte[] downloadPayslip(Long payslipId) {
        EmployeePayroll payslip = findPayslip(payslipId);
        return generatePayslipPdf(payslip);
    }

    @Transactional(readOnly = true)
    public byte[] downloadMyPayslip(Long payslipId) {
        Employee employee = getCurrentEmployee();
        EmployeePayroll payslip = employeePayrollRepository.findByIdAndEmployeeId(payslipId, employee.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Payslip", payslipId));
        return generatePayslipPdf(payslip);
    }

    private PayrollRun processRunEntity(PayrollRun payrollRun, List<Long> employeeIds) {
        if (payrollRun.getStatus() == PayrollRunStatus.APPROVED) {
            throw new BadRequestException("Approved payroll runs cannot be reprocessed");
        }

        List<Employee> employees = resolveEmployees(employeeIds);
        if (employees.isEmpty()) {
            throw new BadRequestException("No eligible active employees found for payroll processing");
        }

        payrollRun.getEmployeePayrolls().clear();
        for (Employee employee : employees) {
            EmployeePayroll employeePayroll = calculateEmployeePayroll(payrollRun, employee);
            payrollRun.getEmployeePayrolls().add(employeePayroll);
        }
        payrollRun.setRunDate(LocalDateTime.now());
        payrollRun.setStatus(PayrollRunStatus.PROCESSED);
        return payrollRunRepository.save(payrollRun);
    }

    private List<Employee> resolveEmployees(List<Long> employeeIds) {
        List<Employee> employees = employeeIds == null || employeeIds.isEmpty()
                ? employeeRepository.findAll()
                : employeeRepository.findAllById(employeeIds);

        if (employeeIds != null && !employeeIds.isEmpty() && employees.size() != Set.copyOf(employeeIds).size()) {
            throw new BadRequestException("One or more selected employees were not found");
        }

        return employees.stream()
                .filter(employee -> employee.getStatus() == EmployeeStatus.ACTIVE)
                .filter(employee -> employee.getSalaryGroup() != null)
                .filter(employee -> employee.getAnnualCtc() != null && employee.getAnnualCtc().compareTo(BigDecimal.ZERO) > 0)
                .sorted(Comparator.comparing(Employee::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    private EmployeePayroll calculateEmployeePayroll(PayrollRun payrollRun, Employee employee) {
        BigDecimal monthlyCtc = scale(employee.getAnnualCtc().divide(TWELVE, 2, RoundingMode.HALF_UP));
        BigDecimal basicSalary = percentage(monthlyCtc, BigDecimal.valueOf(employee.getSalaryGroup().getBasicSalaryPercentage()));

        List<SalaryComponent> components = salaryComponentRepository
                .findBySalaryGroupIdAndActiveTrueOrderByDisplayOrderAscNameAsc(employee.getSalaryGroup().getId());

        EmployeePayroll employeePayroll = EmployeePayroll.builder()
                .payrollRun(payrollRun)
                .employee(employee)
                .basicSalary(basicSalary)
                .grossSalary(BigDecimal.ZERO)
                .totalEarnings(BigDecimal.ZERO)
                .totalDeductions(BigDecimal.ZERO)
                .employerContributions(BigDecimal.ZERO)
                .netSalary(BigDecimal.ZERO)
                .ctc(BigDecimal.ZERO)
                .build();

        List<PayrollItem> items = new ArrayList<>();
        items.add(buildPayrollItem(employeePayroll, "Basic Salary", SalaryComponentType.EARNING,
                SalaryCalculationType.FIXED, basicSalary, basicSalary));

        BigDecimal gross = basicSalary;
        List<SalaryComponent> grossBasedEarnings = new ArrayList<>();

        for (SalaryComponent component : components) {
            if (component.getType() != SalaryComponentType.EARNING) {
                continue;
            }
            if (component.getCalculationType() == SalaryCalculationType.PERCENTAGE_OF_GROSS) {
                grossBasedEarnings.add(component);
                continue;
            }
            BigDecimal amount = calculateComponentAmount(component, basicSalary, gross, monthlyCtc);
            gross = gross.add(amount);
            items.add(buildPayrollItem(employeePayroll, component, amount));
        }

        BigDecimal grossBeforeGrossBasedEarnings = gross;
        for (SalaryComponent component : grossBasedEarnings) {
            BigDecimal amount = percentage(grossBeforeGrossBasedEarnings, component.getValue());
            gross = gross.add(amount);
            items.add(buildPayrollItem(employeePayroll, component, amount));
        }

        BigDecimal deductions = BigDecimal.ZERO;
        BigDecimal employerContributions = BigDecimal.ZERO;
        for (SalaryComponent component : components) {
            if (component.getType() == SalaryComponentType.EARNING) {
                continue;
            }
            BigDecimal amount = calculateComponentAmount(component, basicSalary, gross, monthlyCtc);
            items.add(buildPayrollItem(employeePayroll, component, amount));
            if (component.getType() == SalaryComponentType.DEDUCTION) {
                deductions = deductions.add(amount);
            } else if (component.getType() == SalaryComponentType.EMPLOYER_CONTRIBUTION) {
                employerContributions = employerContributions.add(amount);
            }
        }

        BigDecimal netSalary = gross.subtract(deductions);
        BigDecimal ctc = gross.add(employerContributions);

        employeePayroll.setGrossSalary(scale(gross));
        employeePayroll.setTotalEarnings(scale(gross));
        employeePayroll.setTotalDeductions(scale(deductions));
        employeePayroll.setEmployerContributions(scale(employerContributions));
        employeePayroll.setNetSalary(scale(netSalary));
        employeePayroll.setCtc(scale(ctc));
        employeePayroll.getItems().addAll(items);
        return employeePayroll;
    }

    private BigDecimal calculateComponentAmount(SalaryComponent component, BigDecimal basicSalary, BigDecimal grossSalary, BigDecimal monthlyCtc) {
        return switch (component.getCalculationType()) {
            case FIXED -> scale(component.getValue());
            case PERCENTAGE_OF_BASIC -> percentage(basicSalary, component.getValue());
            case PERCENTAGE_OF_GROSS -> percentage(grossSalary, component.getValue());
            case PERCENTAGE_OF_CTC -> percentage(monthlyCtc, component.getValue());
        };
    }

    private PayrollItem buildPayrollItem(EmployeePayroll employeePayroll, SalaryComponent component, BigDecimal amount) {
        return buildPayrollItem(employeePayroll, component.getName(), component.getType(),
                component.getCalculationType(), component.getValue(), amount);
    }

    private PayrollItem buildPayrollItem(EmployeePayroll employeePayroll, String name, SalaryComponentType type,
                                         SalaryCalculationType calculationType, BigDecimal componentValue, BigDecimal amount) {
        return PayrollItem.builder()
                .employeePayroll(employeePayroll)
                .componentName(name)
                .componentType(type)
                .calculationType(calculationType)
                .componentValue(scale(componentValue))
                .amount(scale(amount))
                .build();
    }

    private SalaryComponent buildComponent(PayrollDtos.SalaryComponentRequest request, SalaryGroup salaryGroup) {
        return SalaryComponent.builder()
                .name(request.getName())
                .description(request.getDescription())
                .type(request.getType())
                .calculationType(request.getCalculationType())
                .value(scale(request.getValue()))
                .salaryGroup(salaryGroup)
                .displayOrder(request.getDisplayOrder() == null ? 0 : request.getDisplayOrder())
                .active(request.getActive() == null || request.getActive())
                .build();
    }

    private PayrollRun findPayrollRun(Long id) {
        return payrollRunRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PayrollRun", id));
    }

    private EmployeePayroll findPayslip(Long id) {
        return employeePayrollRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payslip", id));
    }

    private Employee getCurrentEmployee() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
        if (user.getEmployee() == null) {
            throw new BadRequestException("No employee profile linked to this account");
        }
        return user.getEmployee();
    }

    private PayrollDtos.SalaryComponentResponse toSalaryComponentResponse(SalaryComponent component) {
        SalaryGroup salaryGroup = component.getSalaryGroup();
        return PayrollDtos.SalaryComponentResponse.builder()
                .id(component.getId())
                .name(component.getName())
                .description(component.getDescription())
                .type(component.getType())
                .calculationType(component.getCalculationType())
                .value(component.getValue())
                .salaryGroupId(salaryGroup == null ? null : salaryGroup.getId())
                .salaryGroupName(salaryGroup == null ? null : salaryGroup.getName())
                .displayOrder(component.getDisplayOrder())
                .active(component.isActive())
                .build();
    }

    private PayrollDtos.PayrollRunResponse toPayrollRunResponse(PayrollRun payrollRun) {
        List<EmployeePayroll> employeePayrolls = payrollRun.getEmployeePayrolls();
        BigDecimal totalGross = sum(employeePayrolls.stream().map(EmployeePayroll::getGrossSalary).toList());
        BigDecimal totalDeductions = sum(employeePayrolls.stream().map(EmployeePayroll::getTotalDeductions).toList());
        BigDecimal totalNet = sum(employeePayrolls.stream().map(EmployeePayroll::getNetSalary).toList());
        BigDecimal totalCtc = sum(employeePayrolls.stream().map(EmployeePayroll::getCtc).toList());

        return PayrollDtos.PayrollRunResponse.builder()
                .id(payrollRun.getId())
                .month(payrollRun.getMonth())
                .year(payrollRun.getYear())
                .status(payrollRun.getStatus())
                .runDate(payrollRun.getRunDate())
                .approvedAt(payrollRun.getApprovedAt())
                .approvedBy(payrollRun.getApprovedBy())
                .notes(payrollRun.getNotes())
                .employeeCount(employeePayrolls.size())
                .totalGrossSalary(totalGross)
                .totalDeductions(totalDeductions)
                .totalNetSalary(totalNet)
                .totalCtc(totalCtc)
                .build();
    }

    private PayrollDtos.EmployeePayrollResponse toEmployeePayrollResponse(EmployeePayroll employeePayroll) {
        Employee employee = employeePayroll.getEmployee();
        PayrollRun run = employeePayroll.getPayrollRun();
        return PayrollDtos.EmployeePayrollResponse.builder()
                .id(employeePayroll.getId())
                .payrollRunId(run.getId())
                .month(run.getMonth())
                .year(run.getYear())
                .status(run.getStatus())
                .employeeId(employee.getId())
                .hrEmployeeId(employee.getEmployeeId())
                .employeeName(employee.getName())
                .workingEmail(employee.getWorkingEmail())
                .basicSalary(employeePayroll.getBasicSalary())
                .grossSalary(employeePayroll.getGrossSalary())
                .totalEarnings(employeePayroll.getTotalEarnings())
                .totalDeductions(employeePayroll.getTotalDeductions())
                .employerContributions(employeePayroll.getEmployerContributions())
                .netSalary(employeePayroll.getNetSalary())
                .ctc(employeePayroll.getCtc())
                .items(employeePayroll.getItems().stream().map(this::toPayrollItemResponse).toList())
                .build();
    }

    private PayrollDtos.PayrollItemResponse toPayrollItemResponse(PayrollItem item) {
        return PayrollDtos.PayrollItemResponse.builder()
                .id(item.getId())
                .componentName(item.getComponentName())
                .componentType(item.getComponentType())
                .calculationType(item.getCalculationType())
                .componentValue(item.getComponentValue())
                .amount(item.getAmount())
                .build();
    }

    private byte[] generatePayslipPdf(EmployeePayroll payslip) {
        List<PayrollItem> earnings = itemsByType(payslip, SalaryComponentType.EARNING);
        List<PayrollItem> deductions = itemsByType(payslip, SalaryComponentType.DEDUCTION);
        List<PayrollItem> employerContributions = itemsByType(payslip, SalaryComponentType.EMPLOYER_CONTRIBUTION);
        PdfImage logo = loadLogoImage();

        StringBuilder content = new StringBuilder();
        drawPageBackground(content);
        drawHeader(content, logo);
        drawPayslipInfo(content, payslip);
        drawSalaryCards(content, payslip, earnings, deductions);
        drawEmployerContributions(content, payslip, employerContributions);
        drawPayPeriodNote(content, payslip);
        drawFooter(content);

        return writeStyledPdf(content.toString().getBytes(StandardCharsets.US_ASCII), logo);
    }

    private void drawPageBackground(StringBuilder content) {
        fillRect(content, 0, 0, PDF_WIDTH, PDF_HEIGHT, "FFFFFF");
        strokeRect(content, 0.75, 0.75, PDF_WIDTH - 1.5, PDF_HEIGHT - 1.5, "C8CDD2", 0.75);
    }

    private void drawHeader(StringBuilder content, PdfImage logo) {
        if (logo != null) {
            drawImage(content, "Logo", 50, 38, 250, 74);
        } else {
            drawText(content, "SOFTWARE GAZE", 50, 78, 24, "F2", "1C2836");
            drawText(content, "CODE THE FUTURE WITH US", 52, 103, 11, "F1", "F5AE16");
        }

        fillRect(content, 42, 132, 132, 4, "F5AE16");
        fillRect(content, 174, 132, 379, 4, "172433");
    }

    private void drawPayslipInfo(StringBuilder content, EmployeePayroll payslip) {
        PayrollRun run = payslip.getPayrollRun();
        Employee employee = payslip.getEmployee();

        drawText(content, "PAYSLIP", 45, 178, 28, "F2", "1C2836");
        drawLabelValue(content, "Company", "Software Gaze", 45, 211);
        drawLabelValue(content, "Period", Month.of(run.getMonth()).name() + " " + run.getYear(), 45, 232);
        drawLabelValue(content, "Employee", employee.getName() + " (" + employee.getEmployeeId() + ")", 45, 253);
        drawLabelValue(content, "Email", employee.getWorkingEmail(), 45, 274);
    }

    private void drawLabelValue(StringBuilder content, String label, String value, double x, double y) {
        drawText(content, label, x, y, 11, "F2", "1C2836");
        drawText(content, ":", x + 84, y, 11, "F2", "1C2836");
        drawText(content, safe(value), x + 96, y, 11, "F1", "1C2836");
    }

    private void drawSalaryCards(StringBuilder content, EmployeePayroll payslip,
                                 List<PayrollItem> earnings, List<PayrollItem> deductions) {
        double top = 308;
        double width = 246;
        double height = 210;
        drawPayrollCard(content, "EARNINGS", earnings, "Gross Salary", payslip.getGrossSalary(),
                42, top, width, height, false, null);
        drawPayrollCard(content, "DEDUCTIONS", deductions, "Total Deductions", payslip.getTotalDeductions(),
                307, top, width, height, true, payslip.getNetSalary());
    }

    private void drawPayrollCard(StringBuilder content, String title, List<PayrollItem> items,
                                 String totalLabel, BigDecimal totalAmount, double x, double y,
                                 double width, double height, boolean includeNetSalary, BigDecimal netSalary) {
        strokeRect(content, x, y, width, height, "D5D9DE", 0.8);
        fillRect(content, x, y, width, 34, "172433");
        drawText(content, title, x + 44, y + 23, 12, "F2", "FFFFFF");
        drawIconBadge(content, x + 24, y + 17);

        double rowY = y + 52;
        double rowHeight = Math.min(27, 108.0 / Math.max(items.size(), 1));
        if (items.isEmpty()) {
            drawText(content, "None", x + 10, rowY, 10, "F1", "1C2836");
            drawRightText(content, money(BigDecimal.ZERO), x + width - 10, rowY, 10, "F1", "1C2836");
        } else {
            for (PayrollItem item : items) {
                drawText(content, safe(item.getComponentName()), x + 10, rowY, 10, "F1", "1C2836");
                drawRightText(content, money(item.getAmount()), x + width - 10, rowY, 10, "F1", "1C2836");
                strokeLine(content, x + 10, rowY + 13, x + width - 10, rowY + 13, "E1E4E8", 0.6);
                rowY += rowHeight;
            }
        }

        double totalY = includeNetSalary ? y + height - 76 : y + height - 38;
        fillRect(content, x, totalY - 20, width, 38, "F4F5F7");
        strokeLine(content, x, totalY - 20, x + width, totalY - 20, "D5D9DE", 0.6);
        drawText(content, totalLabel, x + 10, totalY + 4, 11, "F2", "1C2836");
        drawRightText(content, money(totalAmount), x + width - 10, totalY + 4, 11, "F2", "1C2836");

        if (includeNetSalary) {
            double netY = y + height - 38;
            fillRect(content, x, netY - 20, width, 38, "F5AE16");
            drawText(content, "Net Salary", x + 10, netY + 4, 13, "F2", "1C2836");
            drawRightText(content, money(netSalary), x + width - 10, netY + 4, 13, "F2", "1C2836");
        }
    }

    private void drawEmployerContributions(StringBuilder content, EmployeePayroll payslip, List<PayrollItem> items) {
        double x = 42;
        double y = 550;
        double width = 511;
        double height = 72;

        strokeRect(content, x, y, width, height, "D5D9DE", 0.8);
        fillRect(content, x, y, width, 34, "172433");
        drawIconBadge(content, x + 24, y + 17);
        drawText(content, "EMPLOYER CONTRIBUTIONS", x + 44, y + 23, 12, "F2", "FFFFFF");

        if (items.isEmpty()) {
            drawText(content, "None", x + 12, y + 57, 10, "F1", "1C2836");
            drawText(content, money(BigDecimal.ZERO), x + 170, y + 57, 10, "F1", "1C2836");
        } else {
            PayrollItem first = items.get(0);
            drawText(content, safe(first.getComponentName()), x + 12, y + 57, 10, "F1", "1C2836");
            drawText(content, money(first.getAmount()), x + 165, y + 57, 10, "F1", "1C2836");
        }
        drawText(content, "CTC", x + 280, y + 57, 10, "F1", "1C2836");
        drawRightText(content, money(payslip.getCtc()), x + width - 12, y + 57, 10, "F1", "1C2836");
    }

    private void drawPayPeriodNote(StringBuilder content, EmployeePayroll payslip) {
        PayrollRun run = payslip.getPayrollRun();
        YearMonth period = YearMonth.of(run.getYear(), run.getMonth());
        String periodRange = "1 " + monthShort(run.getMonth()) + " " + run.getYear()
                + " - " + period.lengthOfMonth() + " " + monthShort(run.getMonth()) + " " + run.getYear();
        String payDate = period.lengthOfMonth() + " " + monthShort(run.getMonth()) + " " + run.getYear();

        double x = 42;
        double y = 660;
        double width = 511;
        double height = 92;
        fillRect(content, x, y, width, height, "F4F6F8");
        strokeLine(content, x + 170, y + 18, x + 170, y + height - 18, "AAB1BA", 0.7);
        strokeLine(content, x + 340, y + 18, x + 340, y + height - 18, "AAB1BA", 0.7);

        drawText(content, "PAY PERIOD", x + 54, y + 50, 10, "F2", "1C2836");
        drawText(content, periodRange, x + 30, y + 70, 9, "F1", "1C2836");

        drawText(content, "PAY DATE", x + 220, y + 50, 10, "F2", "1C2836");
        drawText(content, payDate, x + 212, y + 70, 9, "F1", "1C2836");

        drawText(content, "NOTE", x + 397, y + 50, 10, "F2", "1C2836");
        drawText(content, "This is a system generated payslip", x + 355, y + 68, 8, "F1", "1C2836");
        drawText(content, "and does not require signature.", x + 365, y + 80, 8, "F1", "1C2836");
    }

    private void drawFooter(StringBuilder content) {
        fillRect(content, 0, 780, PDF_WIDTH, 4, "F5AE16");
        fillRect(content, 0, 784, PDF_WIDTH, 58, "172433");
        drawText(content, "www.softwaregaze.com", 118, 815, 10, "F1", "FFFFFF");
        strokeLine(content, 297, 800, 297, 828, "FFFFFF", 0.7);
        drawText(content, "info@softwaregaze.com", 370, 815, 10, "F1", "FFFFFF");
    }

    private List<PayrollItem> itemsByType(EmployeePayroll payslip, SalaryComponentType type) {
        return payslip.getItems().stream()
                .filter(item -> item.getComponentType() == type)
                .toList();
    }

    private byte[] writeStyledPdf(byte[] stream, PdfImage logo) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        List<Integer> offsets = new ArrayList<>();
        int objectCount = logo == null ? 6 : 7;
        String xObject = logo == null ? "" : " /XObject << /Logo 7 0 R >>";

        write(out, "%PDF-1.4\n");
        offsets.add(out.size());
        write(out, "1 0 obj << /Type /Catalog /Pages 2 0 R >> endobj\n");
        offsets.add(out.size());
        write(out, "2 0 obj << /Type /Pages /Kids [3 0 R] /Count 1 >> endobj\n");
        offsets.add(out.size());
        write(out, "3 0 obj << /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 4 0 R /F2 5 0 R >>" + xObject + " >> /Contents 6 0 R >> endobj\n");
        offsets.add(out.size());
        write(out, "4 0 obj << /Type /Font /Subtype /Type1 /BaseFont /Helvetica >> endobj\n");
        offsets.add(out.size());
        write(out, "5 0 obj << /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >> endobj\n");
        offsets.add(out.size());
        write(out, "6 0 obj << /Length " + stream.length + " >> stream\n");
        out.writeBytes(stream);
        write(out, "endstream\nendobj\n");
        if (logo != null) {
            offsets.add(out.size());
            write(out, "7 0 obj << /Type /XObject /Subtype /Image /Width " + logo.width()
                    + " /Height " + logo.height()
                    + " /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length "
                    + logo.bytes().length + " >> stream\n");
            out.writeBytes(logo.bytes());
            write(out, "\nendstream\nendobj\n");
        }
        int xref = out.size();
        write(out, "xref\n0 " + (objectCount + 1) + "\n0000000000 65535 f \n");
        for (Integer offset : offsets) {
            write(out, String.format("%010d 00000 n \n", offset));
        }
        write(out, "trailer << /Size " + (objectCount + 1) + " /Root 1 0 R >>\nstartxref\n" + xref + "\n%%EOF");
        return out.toByteArray();
    }

    private PdfImage loadLogoImage() {
        try (InputStream inputStream = getClass().getResourceAsStream("/static/assets/company-logo.jpeg")) {
            if (inputStream == null) {
                return null;
            }
            byte[] bytes = inputStream.readAllBytes();
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
            if (image == null) {
                return null;
            }
            return new PdfImage(bytes, image.getWidth(), image.getHeight());
        } catch (IOException ignored) {
            return null;
        }
    }

    private void drawImage(StringBuilder content, String name, double x, double y, double width, double height) {
        content.append("q\n")
                .append(number(width)).append(" 0 0 ").append(number(height)).append(" ")
                .append(number(x)).append(" ").append(number(PDF_HEIGHT - y - height)).append(" cm\n")
                .append("/").append(name).append(" Do\nQ\n");
    }

    private void fillRect(StringBuilder content, double x, double y, double width, double height, String color) {
        appendColor(content, color, "rg");
        content.append(number(x)).append(" ").append(number(PDF_HEIGHT - y - height)).append(" ")
                .append(number(width)).append(" ").append(number(height)).append(" re f\n");
    }

    private void strokeRect(StringBuilder content, double x, double y, double width, double height, String color, double lineWidth) {
        appendColor(content, color, "RG");
        content.append(number(lineWidth)).append(" w ")
                .append(number(x)).append(" ").append(number(PDF_HEIGHT - y - height)).append(" ")
                .append(number(width)).append(" ").append(number(height)).append(" re S\n");
    }

    private void strokeLine(StringBuilder content, double x1, double y1, double x2, double y2, String color, double lineWidth) {
        appendColor(content, color, "RG");
        content.append(number(lineWidth)).append(" w ")
                .append(number(x1)).append(" ").append(number(PDF_HEIGHT - y1)).append(" m ")
                .append(number(x2)).append(" ").append(number(PDF_HEIGHT - y2)).append(" l S\n");
    }

    private void drawIconBadge(StringBuilder content, double cx, double cy) {
        fillRect(content, cx - 11, cy - 11, 22, 22, "FFFFFF");
        strokeRect(content, cx - 11, cy - 11, 22, 22, "F5AE16", 0.9);
        drawText(content, "*", cx - 2.5, cy + 4, 13, "F2", "F5AE16");
    }

    private void drawText(StringBuilder content, String text, double x, double y, int size, String font, String color) {
        appendColor(content, color, "rg");
        content.append("BT /").append(font).append(" ").append(size).append(" Tf ")
                .append(number(x)).append(" ").append(number(PDF_HEIGHT - y)).append(" Td (")
                .append(escapePdf(text)).append(") Tj ET\n");
    }

    private void drawRightText(StringBuilder content, String text, double rightX, double y, int size, String font, String color) {
        drawText(content, text, rightX - approximateTextWidth(text, size), y, size, font, color);
    }

    private double approximateTextWidth(String text, int size) {
        return safe(text).length() * size * 0.52;
    }

    private void appendColor(StringBuilder content, String hex, String operator) {
        hex = hex == null ? "000000" : hex.trim();
        if (hex.startsWith("#")) {
            hex = hex.substring(1);
        }
        if (hex.length() != 6) {
            hex = "000000";
        }
        int r = Integer.parseInt(hex.substring(0, 2), 16);
        int g = Integer.parseInt(hex.substring(2, 4), 16);
        int b = Integer.parseInt(hex.substring(4, 6), 16);
        content.append(number(r / 255.0)).append(" ")
                .append(number(g / 255.0)).append(" ")
                .append(number(b / 255.0)).append(" ")
                .append(operator).append("\n");
    }

    private void write(ByteArrayOutputStream out, String value) {
        out.writeBytes(value.getBytes(StandardCharsets.US_ASCII));
    }

    private String escapePdf(String value) {
        return safe(value).replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String monthShort(int month) {
        return Month.of(month).name().substring(0, 3);
    }

    private String money(BigDecimal amount) {
        return "BDT " + new DecimalFormat("#,##0.00").format(scale(amount));
    }

    private String number(double value) {
        if (Math.abs(value - Math.rint(value)) < 0.0001) {
            return String.valueOf((long) Math.rint(value));
        }
        return BigDecimal.valueOf(value).setScale(3, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }

    private record PdfImage(byte[] bytes, int width, int height) {
    }

    private BigDecimal percentage(BigDecimal amount, BigDecimal rate) {
        return scale(amount.multiply(rate).divide(HUNDRED, 2, RoundingMode.HALF_UP));
    }

    private BigDecimal sum(List<BigDecimal> values) {
        return scale(values.stream()
                .filter(value -> value != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    private BigDecimal scale(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value.setScale(2, RoundingMode.HALF_UP);
    }
}
