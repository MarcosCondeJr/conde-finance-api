package com.marcoscondejr.conde_finance_api.controller;

import com.marcoscondejr.conde_finance_api.dto.balance.MonthlyBalanceResponseDTO;
import com.marcoscondejr.conde_finance_api.service.MonthlyBalanceService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.YearMonth;

@RestController
@RequestMapping("api/monthly-balance")
@Tag(name = "Monthly Balance")
public class MonthlyBalanceController {

    @Autowired
    private MonthlyBalanceService service;

    @GetMapping
    public ResponseEntity<MonthlyBalanceResponseDTO> getBalance(
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM") YearMonth month
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(this.service.getBalance(month));
    }
}
