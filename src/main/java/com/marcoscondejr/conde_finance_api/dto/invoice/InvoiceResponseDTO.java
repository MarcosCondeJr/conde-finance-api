package com.marcoscondejr.conde_finance_api.dto.invoice;

import com.marcoscondejr.conde_finance_api.enums.InvoiceStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record InvoiceResponseDTO(
        Long id,
        Long creditCardId,
        String referenceMonth,
        LocalDate closingDate,
        LocalDate dueDate,
        BigDecimal total,
        InvoiceStatus status,
        LocalDateTime paidAt
) {
}
