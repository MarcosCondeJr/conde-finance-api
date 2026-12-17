package com.marcoscondejr.conde_finance_api.controller;

import com.marcoscondejr.conde_finance_api.dto.recurring.RecurringExpenseMonthResponseDTO;
import com.marcoscondejr.conde_finance_api.dto.recurring.RecurringExpenseRequestDTO;
import com.marcoscondejr.conde_finance_api.dto.recurring.RecurringExpenseResponseDTO;
import com.marcoscondejr.conde_finance_api.dto.recurring.RecurringExpenseUpdateDTO;
import com.marcoscondejr.conde_finance_api.dto.transaction.TransactionResponseDTO;
import com.marcoscondejr.conde_finance_api.service.RecurringExpenseService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("api/recurring-expense")
@Tag(name = "Recurring Expense")
public class RecurringExpenseController {

    @Autowired
    private RecurringExpenseService service;

    @GetMapping
    public ResponseEntity<List<RecurringExpenseResponseDTO>> getRecurringExpenses() {
        return ResponseEntity.status(HttpStatus.OK).body(this.service.getRecurringExpenses());
    }

    @PostMapping
    public ResponseEntity<RecurringExpenseResponseDTO> saveRecurringExpense(
            @RequestBody @Valid RecurringExpenseRequestDTO data
    ) {
        RecurringExpenseResponseDTO recurring = this.service.saveRecurringExpense(data);
        return ResponseEntity.status(HttpStatus.CREATED).body(recurring);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<RecurringExpenseResponseDTO> updateRecurringExpense(
            @PathVariable("id") Long id, @RequestBody @Valid RecurringExpenseUpdateDTO data
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(this.service.updateRecurringExpense(id, data));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteRecurringExpense(@PathVariable("id") Long id) {
        return this.service.deleteRecurringExpense(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NO_CONTENT).build());
    }

    @PostMapping("/generate")
    public ResponseEntity<List<TransactionResponseDTO>> generate(
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM") YearMonth month
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(this.service.generate(month));
    }

    @GetMapping("/{id}/months")
    public ResponseEntity<List<RecurringExpenseMonthResponseDTO>> getMonths(@PathVariable("id") Long id) {
        return ResponseEntity.status(HttpStatus.OK).body(this.service.getMonths(id));
    }

    @PostMapping("/{id}/skip")
    public ResponseEntity<RecurringExpenseMonthResponseDTO> skip(
            @PathVariable("id") Long id,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM") YearMonth month
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(this.service.skip(id, month));
    }

    @DeleteMapping("/{id}/months/{month}")
    public ResponseEntity<?> reopen(
            @PathVariable("id") Long id,
            @PathVariable("month") @DateTimeFormat(pattern = "yyyy-MM") YearMonth month
    ) {
        this.service.reopen(id, month);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}
