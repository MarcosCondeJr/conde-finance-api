package com.marcoscondejr.conde_finance_api.dto.creditcard;

import jakarta.validation.constraints.*;

public record CreditCardRequestDTO(
        @NotBlank(message = "A descrição é obrigatória")
        @Size(max = 100, message = "A descrição precisa conter no máximo 100 caracteres")
        String description,

        @NotNull(message = "A conta é obrigatória")
        Long accountId,

        @NotNull(message = "O dia de fechamento é obrigatório")
        @Min(value = 1, message = "O dia de fechamento deve estar entre 1 e 28")
        @Max(value = 28, message = "O dia de fechamento deve estar entre 1 e 28")
        Integer closingDay,

        @NotNull(message = "O dia de vencimento é obrigatório")
        @Min(value = 1, message = "O dia de vencimento deve estar entre 1 e 28")
        @Max(value = 28, message = "O dia de vencimento deve estar entre 1 e 28")
        Integer dueDay
) {
}
