package com.marcoscondejr.conde_finance_api.dto.dashboard;

import java.time.YearMonth;
import java.util.List;

public record DashboardResponseDTO(
        YearMonth month,
        DashboardTotalsDTO totals,
        List<MonthlySeriesItemDTO> monthlySeries,
        List<DashboardAccountDTO> accounts,
        List<TopExpenseCategoryDTO> topExpenseCategories
) {
}
