package com.ajmayen.softwaregazehr.repository;

import com.ajmayen.softwaregazehr.model.EmployeePayroll;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EmployeePayrollRepository extends JpaRepository<EmployeePayroll, Long> {
    @Query("select ep from EmployeePayroll ep join ep.employee e where ep.payrollRun.id = :payrollRunId order by lower(e.name)")
    List<EmployeePayroll> findByPayrollRunIdOrderByEmployeeNameAsc(@Param("payrollRunId") Long payrollRunId);

    @Query("select ep from EmployeePayroll ep join ep.payrollRun pr where ep.employee.id = :employeeId order by pr.year desc, pr.month desc")
    List<EmployeePayroll> findByEmployeeIdOrderByPayrollRunYearDescPayrollRunMonthDesc(@Param("employeeId") Long employeeId);

    Optional<EmployeePayroll> findByIdAndEmployeeId(Long id, Long employeeId);
}
