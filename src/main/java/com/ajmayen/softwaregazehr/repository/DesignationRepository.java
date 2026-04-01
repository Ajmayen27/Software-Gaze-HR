package com.ajmayen.softwaregazehr.repository;

import com.ajmayen.softwaregazehr.model.Designation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DesignationRepository extends JpaRepository<Designation,Long> {
    List<Designation> findByDepartmentId(Long departmentId);
    boolean existsByNameIgnoreCaseAndDepartmentId(String name, Long departmentId);
}
