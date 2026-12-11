package com.marcoscondejr.conde_finance_api.dto.balance;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

public record MonthlyBalanceResponseDTO(
        YearMonth month,
        BigDecimal revenue,
        BigDecimal expense,
        BigDecimal result,
        BigDecimal savedToSavings,
        BigDecimal withdrawnFromSavings,
        BigDecimal pendingRecurring,
        BigDecimal freeToSpend,
        List<CategoryBalanceDTO> categories
) {
}
