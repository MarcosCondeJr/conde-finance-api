package com.marcoscondejr.conde_finance_api.controller;

import com.marcoscondejr.conde_finance_api.dto.transfer.TransferRequestDTO;
import com.marcoscondejr.conde_finance_api.dto.transfer.TransferResponseDTO;
import com.marcoscondejr.conde_finance_api.service.TransferService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("api/transfer")
@Tag(name = "Transfer")
public class TransferController {

    @Autowired
    private TransferService service;

    @GetMapping
    public ResponseEntity<List<TransferResponseDTO>> getTransfers(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(this.service.getTransfers(startDate, endDate));
    }

    @PostMapping
    public ResponseEntity<TransferResponseDTO> saveTransfer(@RequestBody @Valid TransferRequestDTO data) {
        TransferResponseDTO transfer = this.service.saveTransfer(data);
        return ResponseEntity.status(HttpStatus.CREATED).body(transfer);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteTransfer(@PathVariable("id") Long id) {
        this.service.deleteTransfer(id);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}
