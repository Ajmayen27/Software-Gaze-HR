package com.ajmayen.softwaregazehr.repository;

import com.ajmayen.softwaregazehr.model.Shift;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ShiftRepository extends JpaRepository<Shift,Long> {
    boolean existsByNameIgnoreCase(String name);
}
