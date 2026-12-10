package com.marcoscondejr.conde_finance_api.dto.recurring;

import java.math.BigDecimal;
import java.time.YearMonth;

public record RecurringExpenseResponseDTO(
        Long id,
        String description,
        BigDecimal amount,
        Long categoryId,
        Long accountId,
        int dueDay,
        YearMonth startMonth,
        YearMonth endMonth,
        boolean active
) {
}
