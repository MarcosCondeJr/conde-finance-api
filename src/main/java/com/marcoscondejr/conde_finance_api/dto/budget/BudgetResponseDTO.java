package com.marcoscondejr.conde_finance_api.dto.budget;

import java.math.BigDecimal;
import java.time.YearMonth;

public record BudgetResponseDTO(
        Long id,
        Long categoryId,
        String categoryName,
        YearMonth startMonth,
        BigDecimal amount
) {
}
