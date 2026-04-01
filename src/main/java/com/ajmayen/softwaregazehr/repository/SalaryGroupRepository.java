package com.ajmayen.softwaregazehr.repository;

import com.ajmayen.softwaregazehr.model.SalaryGroup;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SalaryGroupRepository extends JpaRepository<SalaryGroup,Long> {

    boolean existsByNameIgnoreCase(String name);
}
