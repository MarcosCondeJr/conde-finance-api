package com.marcoscondejr.conde_finance_api.dto.dashboard;

import java.math.BigDecimal;
import java.time.YearMonth;

public record MonthlySeriesItemDTO(
        YearMonth month,
        BigDecimal revenue,
        BigDecimal expense
) {
}
