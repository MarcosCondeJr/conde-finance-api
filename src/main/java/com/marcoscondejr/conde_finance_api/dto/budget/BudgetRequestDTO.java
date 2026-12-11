package com.marcoscondejr.conde_finance_api.dto.budget;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.YearMonth;

public record BudgetRequestDTO(
        @NotNull(message = "A categoria é obrigatória")
        Long categoryId,

        @NotNull(message = "O mês inicial é obrigatório")
        YearMonth startMonth,

        @DecimalMin(value = "0.00", message = "O limite não pode ser negativo")
        @Digits(integer = 12, fraction = 2, message = "O limite deve ter no máximo 12 dígitos e 2 casas decimais")
        BigDecimal amount
) {
}
