package com.marcoscondejr.conde_finance_api.dto.balance;

import com.marcoscondejr.conde_finance_api.enums.CategoryType;

import java.math.BigDecimal;

public record CategoryBalanceDTO(
        Long categoryId,
        String name,
        CategoryType categoryType,
        BigDecimal total,
        BigDecimal limit,
        BigDecimal remaining,
        BigDecimal percentUsed,
        boolean overLimit
) {
}
