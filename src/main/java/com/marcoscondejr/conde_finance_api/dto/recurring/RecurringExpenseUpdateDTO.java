package com.marcoscondejr.conde_finance_api.dto.recurring;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.YearMonth;

/**
 * Valor alterado vale só para os meses que ainda não foram gerados.
 */
public record RecurringExpenseUpdateDTO(
        @Size(max = 200, message = "A descrição precisa conter no máximo 200 caracteres")
        String description,

        @DecimalMin(value = "0.01", message = "O valor deve ser maior que zero")
        @Digits(integer = 12, fraction = 2, message = "O valor deve ter no máximo 12 dígitos e 2 casas decimais")
        BigDecimal amount,

        Long categoryId,

        @Min(value = 1, message = "O dia de vencimento deve estar entre 1 e 28")
        @Max(value = 28, message = "O dia de vencimento deve estar entre 1 e 28")
        Integer dueDay,

        YearMonth endMonth,

        Boolean active
) {
}
