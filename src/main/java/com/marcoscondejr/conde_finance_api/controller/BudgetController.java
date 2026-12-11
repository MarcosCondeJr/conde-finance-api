package com.marcoscondejr.conde_finance_api.controller;

import com.marcoscondejr.conde_finance_api.dto.budget.BudgetRequestDTO;
import com.marcoscondejr.conde_finance_api.dto.budget.BudgetResponseDTO;
import com.marcoscondejr.conde_finance_api.service.BudgetService;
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
@RequestMapping("api/budget")
@Tag(name = "Budget")
public class BudgetController {

    @Autowired
    private BudgetService service;

    @GetMapping
    public ResponseEntity<List<BudgetResponseDTO>> getBudgets(
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM") YearMonth month
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(this.service.getBudgets(month));
    }

    @GetMapping("/category/{categoryId}")
    public ResponseEntity<List<BudgetResponseDTO>> getHistory(@PathVariable("categoryId") Long categoryId) {
        return ResponseEntity.status(HttpStatus.OK).body(this.service.getHistory(categoryId));
    }

    @PutMapping
    public ResponseEntity<BudgetResponseDTO> saveBudget(@RequestBody @Valid BudgetRequestDTO data) {
        return ResponseEntity.status(HttpStatus.OK).body(this.service.saveBudget(data));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteBudget(@PathVariable("id") Long id) {
        this.service.deleteBudget(id);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}
