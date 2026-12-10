package com.marcoscondejr.conde_finance_api.dto.recurring;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.YearMonth;

public record RecurringExpenseRequestDTO(
        @NotBlank(message = "A descrição é obrigatória")
        @Size(max = 200, message = "A descrição precisa conter no máximo 200 caracteres")
        String description,

        @NotNull(message = "O valor é obrigatório")
        @DecimalMin(value = "0.01", message = "O valor deve ser maior que zero")
        @Digits(integer = 12, fraction = 2, message = "O valor deve ter no máximo 12 dígitos e 2 casas decimais")
        BigDecimal amount,

        @NotNull(message = "A categoria é obrigatória")
        Long categoryId,

        @NotNull(message = "A conta é obrigatória")
        Long accountId,

        @NotNull(message = "O dia de vencimento é obrigatório")
        @Min(value = 1, message = "O dia de vencimento deve estar entre 1 e 28")
        @Max(value = 28, message = "O dia de vencimento deve estar entre 1 e 28")
        Integer dueDay,

        @NotNull(message = "O mês inicial é obrigatório")
        YearMonth startMonth,

        YearMonth endMonth
) {
}
