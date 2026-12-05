package com.marcoscondejr.conde_finance_api.dto.creditcard;

import jakarta.validation.constraints.*;

public record CreditCardUpdateDTO(
        @Size(max = 100, message = "A descrição precisa conter no máximo 100 caracteres")
        String description,

        Long accountId,

        @Min(value = 1, message = "O dia de fechamento deve estar entre 1 e 28")
        @Max(value = 28, message = "O dia de fechamento deve estar entre 1 e 28")
        Integer closingDay,

        @Min(value = 1, message = "O dia de vencimento deve estar entre 1 e 28")
        @Max(value = 28, message = "O dia de vencimento deve estar entre 1 e 28")
        Integer dueDay,

        Boolean active
) {
}
