package com.marcoscondejr.conde_finance_api.dto.dashboard;

import java.math.BigDecimal;

public record DashboardTotalsDTO(
        BigDecimal revenue,
        BigDecimal expense,
        long transactionCount
) {
}
