package com.marcoscondejr.conde_finance_api.dto.savings;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SavingsRequestDTO(
        @NotNull(message = "A conta é obrigatória")
        Long accountId,

        @NotBlank(message = "O nome da caixinha é obrigatório")
        @Size(max = 100, message = "O nome precisa conter no máximo 100 caracteres")
        String name
) {
}
