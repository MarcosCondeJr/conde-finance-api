package com.marcoscondejr.conde_finance_api.dto.dashboard;

import java.math.BigDecimal;

public record DashboardAccountDTO(
        Long id,
        String description,
        String bankName,
        BigDecimal balance,
        BigDecimal savingsBalance,
        boolean active
) {
}
