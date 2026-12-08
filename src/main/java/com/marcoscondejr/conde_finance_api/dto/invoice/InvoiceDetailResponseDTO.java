package com.marcoscondejr.conde_finance_api.dto.invoice;

import com.marcoscondejr.conde_finance_api.dto.transaction.TransactionResponseDTO;

import java.util.List;

public record InvoiceDetailResponseDTO(
        InvoiceResponseDTO invoice,
        List<TransactionResponseDTO> transactions
) {
}
