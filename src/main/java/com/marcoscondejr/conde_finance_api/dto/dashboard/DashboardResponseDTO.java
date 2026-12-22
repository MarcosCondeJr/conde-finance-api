package com.marcoscondejr.conde_finance_api.dto.dashboard;

import java.time.YearMonth;

public record DashboardResponseDTO(
        YearMonth month,
        DashboardTotalsDTO totals
) {
}
