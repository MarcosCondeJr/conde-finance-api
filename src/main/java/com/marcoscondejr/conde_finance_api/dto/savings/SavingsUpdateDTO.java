package com.marcoscondejr.conde_finance_api.dto.savings;

import jakarta.validation.constraints.Size;

public record SavingsUpdateDTO(
        @Size(min = 1, max = 100, message = "O nome precisa conter entre 1 e 100 caracteres")
        String name,

        Boolean active
) {
}
