package com.marcoscondejr.conde_finance_api.dto.savings;

import java.math.BigDecimal;

public record SavingsResponseDTO(
        Long id,
        Long accountId,
        String name,
        BigDecimal balance,
        boolean active
) {
}
