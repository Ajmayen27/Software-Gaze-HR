package com.ajmayen.softwaregazehr.repository;

import com.ajmayen.softwaregazehr.model.SalaryComponent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SalaryComponentRepository extends JpaRepository<SalaryComponent, Long> {
    List<SalaryComponent> findBySalaryGroupIdOrderByDisplayOrderAscNameAsc(Long salaryGroupId);
    List<SalaryComponent> findBySalaryGroupIdAndActiveTrueOrderByDisplayOrderAscNameAsc(Long salaryGroupId);
    List<SalaryComponent> findBySalaryGroupIsNullOrderByDisplayOrderAscNameAsc();
    boolean existsBySalaryGroupIdAndNameIgnoreCase(Long salaryGroupId, String name);
}
