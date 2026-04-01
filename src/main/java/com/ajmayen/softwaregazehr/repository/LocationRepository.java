package com.ajmayen.softwaregazehr.repository;

import com.ajmayen.softwaregazehr.model.Location;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface LocationRepository extends JpaRepository<Location,Long> {
    boolean existsByNameIgnoreCase(String name);
}
