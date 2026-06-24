package com.ajmayen.softwaregazehr.repository;

import com.ajmayen.softwaregazehr.model.Expense;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ExpenseRepository extends JpaRepository<Expense,Long>, JpaSpecificationExecutor<Expense> {

    @Override
    @EntityGraph(attributePaths = "screenshot")
    List<Expense> findAll(Specification<Expense> spec, Sort sort);
}
