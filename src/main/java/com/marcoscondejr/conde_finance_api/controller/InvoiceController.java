package com.marcoscondejr.conde_finance_api.controller;

import com.marcoscondejr.conde_finance_api.dto.invoice.InvoiceDetailResponseDTO;
import com.marcoscondejr.conde_finance_api.dto.invoice.InvoicePayRequestDTO;
import com.marcoscondejr.conde_finance_api.dto.invoice.InvoiceResponseDTO;
import com.marcoscondejr.conde_finance_api.service.InvoiceService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("api/invoice")
@Tag(name = "Invoice")
public class InvoiceController {

    @Autowired
    private InvoiceService service;

    @GetMapping("/{id}")
    public ResponseEntity<InvoiceDetailResponseDTO> getInvoice(@PathVariable("id") Long id) {
        return ResponseEntity.status(HttpStatus.OK).body(this.service.getInvoice(id));
    }

    @PostMapping("/{id}/pay")
    public ResponseEntity<InvoiceResponseDTO> payInvoice(
            @PathVariable("id") Long id, @RequestBody @Valid InvoicePayRequestDTO data
    ) {
        InvoiceResponseDTO invoice = this.service.pay(id, data.accountId());
        return ResponseEntity.status(HttpStatus.OK).body(invoice);
    }
}
