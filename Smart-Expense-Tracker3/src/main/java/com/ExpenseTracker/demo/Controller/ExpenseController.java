package com.ExpenseTracker.demo.Controller;

import com.ExpenseTracker.demo.Entity.Expense;
import com.ExpenseTracker.demo.Service.ExpenseService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/expenses")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class ExpenseController {

    private final ExpenseService expenseService;

    @PostMapping
    public ResponseEntity<Expense> addExpense(@RequestBody Expense expense) {
        return new ResponseEntity<>(expenseService.createExpense(expense), HttpStatus.CREATED);
    }

    @PostMapping(value = "/scan-receipt", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Expense> scanAndSaveReceipt(@RequestParam("receipt") MultipartFile receipt) throws IOException {
        Expense saved = expenseService.scanAndSaveReceipt(receipt);
        return new ResponseEntity<>(saved, HttpStatus.CREATED);
    }
    

    @GetMapping
    public ResponseEntity<List<Expense>> getAllExpenses() {
        return ResponseEntity.ok(expenseService.getAllExpenses());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Expense> getExpenseById(@PathVariable Long id) {
        return ResponseEntity.ok(expenseService.getExpenseById(id));
    }

    @GetMapping("/{id}/receipt")
    public ResponseEntity<byte[]> viewReceipt(@PathVariable Long id) {
        Expense expense = expenseService.getExpenseReceipt(id);
        if (expense.getReceiptData() == null || expense.getReceiptData().length == 0) {
            return ResponseEntity.notFound().build();
        }
        MediaType mediaType = expense.getReceiptContentType() != null
                ? MediaType.parseMediaType(expense.getReceiptContentType())
                : MediaType.APPLICATION_OCTET_STREAM;

        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" +
                        (expense.getReceiptName() != null ? expense.getReceiptName() : "receipt") + "\"")
                .body(expense.getReceiptData());
    }

    @PutMapping("/{id}")
    public ResponseEntity<Expense> updateExpense(@PathVariable Long id, @RequestBody Expense expense) {
        return ResponseEntity.ok(expenseService.updateExpense(id, expense));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteExpense(@PathVariable Long id) {
        expenseService.deleteExpense(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/insights")
    public ResponseEntity<String> getAiInsights() {
        return ResponseEntity.ok(expenseService.generateAiSpendingAdvice());
    }
}