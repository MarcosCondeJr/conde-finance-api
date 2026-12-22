package com.marcoscondejr.conde_finance_api.dto.dashboard;

import java.math.BigDecimal;

public record TopExpenseCategoryDTO(
        Long categoryId,
        String name,
        BigDecimal total,
        BigDecimal percent
) {
}
