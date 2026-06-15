package com.ajmayen.softwaregazehr.repository;

import com.ajmayen.softwaregazehr.model.Expense;
import com.ajmayen.softwaregazehr.model.ExpenseTag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface ExpenseRepository extends JpaRepository<Expense,Long> {


    @Query("""
            SELECT e FROM Expense e
            WHERE (:startDate IS NULL OR e.date >= :startDate)
              AND (:endDate IS NULL OR e.date <= :endDate)
              AND (:tag IS NULL OR LOWER(e.tag) = LOWER(:tag))
              AND (:billType IS NULL OR LOWER(e.billType) = LOWER(:billType))
            """)
    Page<Expense> searchExpenses(@Param("startDate") LocalDate startDate,
                                 @Param("endDate") LocalDate endDate,
                                 @Param("tag") ExpenseTag tag,
                                 @Param("billType") String billType,
                                 Pageable pageable);

    @Query("""
            SELECT e FROM Expense e
            WHERE (:startDate IS NULL OR e.date >= :startDate)
              AND (:endDate IS NULL OR e.date <= :endDate)
              AND (:tag IS NULL OR LOWER(e.tag) = LOWER(:tag))
              AND (:billType IS NULL OR LOWER(e.billType) = LOWER(:billType))
            ORDER BY e.date ASC, e.id ASC
            """)
    List<Expense> findExpensesForReport(@Param("startDate") LocalDate startDate,
                                        @Param("endDate") LocalDate endDate,
                                        @Param("tag") ExpenseTag tag,
                                        @Param("billType") String billType);

}
