package com.marcoscondejr.conde_finance_api.controller;

import com.marcoscondejr.conde_finance_api.dto.creditcard.CreditCardRequestDTO;
import com.marcoscondejr.conde_finance_api.dto.creditcard.CreditCardResponseDTO;
import com.marcoscondejr.conde_finance_api.dto.creditcard.CreditCardUpdateDTO;
import com.marcoscondejr.conde_finance_api.dto.invoice.InvoiceResponseDTO;
import com.marcoscondejr.conde_finance_api.service.CreditCardService;
import com.marcoscondejr.conde_finance_api.service.InvoiceService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("api/credit-card")
@Tag(name = "Credit Card")
public class CreditCardController {

    @Autowired
    private CreditCardService service;

    @Autowired
    private InvoiceService invoiceService;

    @GetMapping
    public ResponseEntity<List<CreditCardResponseDTO>> getCreditCards() {
        return ResponseEntity.status(HttpStatus.OK).body(this.service.getCreditCards());
    }

    @PostMapping
    public ResponseEntity<CreditCardResponseDTO> saveCreditCard(@RequestBody @Valid CreditCardRequestDTO data) {
        CreditCardResponseDTO card = this.service.saveCreditCard(data);
        return ResponseEntity.status(HttpStatus.CREATED).body(card);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<CreditCardResponseDTO> updateCreditCard(
            @PathVariable("id") Long id, @RequestBody @Valid CreditCardUpdateDTO data
    ) {
        CreditCardResponseDTO card = this.service.updateCreditCard(id, data);
        return ResponseEntity.status(HttpStatus.OK).body(card);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteCreditCard(@PathVariable("id") Long id) {
        return this.service.deleteCreditCard(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NO_CONTENT).build());
    }

    @GetMapping("/{id}/invoices")
    public ResponseEntity<List<InvoiceResponseDTO>> getInvoices(@PathVariable("id") Long id) {
        return ResponseEntity.status(HttpStatus.OK).body(this.invoiceService.getInvoicesByCard(id));
    }
}
