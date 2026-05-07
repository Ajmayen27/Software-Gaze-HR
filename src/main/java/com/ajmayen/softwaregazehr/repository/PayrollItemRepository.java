package com.ajmayen.softwaregazehr.repository;

import com.ajmayen.softwaregazehr.model.PayrollItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PayrollItemRepository extends JpaRepository<PayrollItem, Long> {
}
