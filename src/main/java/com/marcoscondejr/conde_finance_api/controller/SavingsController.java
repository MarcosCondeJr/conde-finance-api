package com.marcoscondejr.conde_finance_api.controller;

import com.marcoscondejr.conde_finance_api.dto.savings.SavingsRequestDTO;
import com.marcoscondejr.conde_finance_api.dto.savings.SavingsResponseDTO;
import com.marcoscondejr.conde_finance_api.dto.savings.SavingsUpdateDTO;
import com.marcoscondejr.conde_finance_api.service.SavingsService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("api/savings")
@Tag(name = "Savings")
public class SavingsController {

    @Autowired
    private SavingsService service;

    @GetMapping
    public ResponseEntity<List<SavingsResponseDTO>> getSavings(@RequestParam(required = false) Long accountId) {
        return ResponseEntity.status(HttpStatus.OK).body(this.service.getSavings(accountId));
    }

    @PostMapping
    public ResponseEntity<SavingsResponseDTO> saveSavings(@RequestBody @Valid SavingsRequestDTO data) {
        return ResponseEntity.status(HttpStatus.CREATED).body(this.service.saveSavings(data));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<SavingsResponseDTO> updateSavings(
            @PathVariable("id") Long id, @RequestBody @Valid SavingsUpdateDTO data
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(this.service.updateSavings(id, data));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteSavings(@PathVariable("id") Long id) {
        return this.service.deleteSavings(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NO_CONTENT).build());
    }
}
