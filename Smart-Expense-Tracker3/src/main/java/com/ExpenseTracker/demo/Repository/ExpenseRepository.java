package com.ExpenseTracker.demo.Repository;

import com.ExpenseTracker.demo.Entity.Expense;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface ExpenseRepository extends JpaRepository<Expense, Long> {
    List<Expense> findByCategoryIgnoreCase(String category);
    List<Expense> findByExpenseDateBetween(LocalDate startDate, LocalDate endDate);
}