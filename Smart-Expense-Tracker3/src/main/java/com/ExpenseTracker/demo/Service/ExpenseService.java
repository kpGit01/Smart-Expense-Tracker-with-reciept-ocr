package com.ExpenseTracker.demo.Service;

import com.ExpenseTracker.demo.Entity.Expense;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

public interface ExpenseService {
    Expense createExpense(Expense expense);
    List<Expense> getAllExpenses();
    Expense getExpenseById(Long id);
    Expense updateExpense(Long id, Expense expenseDetails);
    void deleteExpense(Long id);
    String autoCategorizeWithAi(String title, String description);
    String generateAiSpendingAdvice();
    Expense scanAndSaveReceipt(MultipartFile file) throws IOException;
    Expense getExpenseReceipt(Long id);
}