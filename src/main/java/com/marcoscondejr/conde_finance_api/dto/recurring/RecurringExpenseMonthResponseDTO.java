package com.marcoscondejr.conde_finance_api.dto.recurring;

import java.time.YearMonth;

/**
 * status: GENERATED (lançamento existe), REMOVED (gerado, mas o lançamento foi excluído) ou SKIPPED (pulado)
 */
public record RecurringExpenseMonthResponseDTO(
        Long recurringExpenseId,
        YearMonth month,
        String status,
        Long transactionId
) {
}
