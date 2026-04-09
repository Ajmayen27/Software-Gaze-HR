package com.ajmayen.softwaregazehr.repository;

import com.ajmayen.softwaregazehr.model.Employee;
import com.ajmayen.softwaregazehr.model.EmployeeStatus;
import com.ajmayen.softwaregazehr.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EmployeeRepository extends JpaRepository<Employee, Long>, JpaSpecificationExecutor<Employee> {

    Optional<Employee> findByEmployeeId(String employeeId);
    Optional<Employee> findByWorkingEmail(String workingEmail);
    boolean existsByWorkingEmail(String workingEmail);
    boolean existsByEmployeeId(String employeeId);

    @Query("SELECT COUNT(e) FROM Employee e WHERE e.status = :status")
    long countByStatus(@Param("status") EmployeeStatus status);

    @Query("SELECT COALESCE(MAX(CAST(SUBSTRING(e.employeeId, 5) AS int)), 0) FROM Employee e " +
            "WHERE e.employeeId LIKE 'emp-%'")
    Integer findMaxEmployeeIdSequence();

    Page<Employee> findByStatus(EmployeeStatus status, Pageable pageable);

    default List<Employee> findAllBySpec(EmployeeSpecification spec) {
        return findAll(spec);
    }



}
