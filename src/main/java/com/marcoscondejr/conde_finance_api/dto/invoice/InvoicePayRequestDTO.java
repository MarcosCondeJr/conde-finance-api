package com.marcoscondejr.conde_finance_api.dto.invoice;

import jakarta.validation.constraints.NotNull;

public record InvoicePayRequestDTO(
        @NotNull(message = "A conta de pagamento é obrigatória")
        Long accountId
) {
}
