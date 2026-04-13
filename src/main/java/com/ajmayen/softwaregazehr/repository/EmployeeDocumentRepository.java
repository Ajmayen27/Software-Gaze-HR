package com.ajmayen.softwaregazehr.repository;

import com.ajmayen.softwaregazehr.model.EmployeeDocument;
import jakarta.persistence.criteria.Fetch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;


import java.util.List;
import java.util.Optional;


@Repository
public interface EmployeeDocumentRepository extends JpaRepository<EmployeeDocument, Long> {


    // Spring Data derived query — no @Query needed
    List<EmployeeDocument> findByEmployeeIdOrderByDocumentType(Long employeeId);

    Optional<EmployeeDocument> findByEmployeeIdAndDocumentType(
            Long employeeId, String documentType);

    boolean existsByEmployeeIdAndDocumentType(Long employeeId, String documentType);

    @Modifying
    @Query("DELETE FROM EmployeeDocument d " +
            "WHERE d.employee.id = :employeeId " +
            "AND d.documentType = :documentType")
    void deleteByEmployeeIdAndDocumentType(
            @Param("employeeId") Long employeeId,
            @Param("documentType") String documentType);

    @Modifying
    @Query("DELETE FROM EmployeeDocument d WHERE d.employee.id = :employeeId")
    void deleteAllByEmployeeId(@Param("employeeId") Long employeeId);


}
