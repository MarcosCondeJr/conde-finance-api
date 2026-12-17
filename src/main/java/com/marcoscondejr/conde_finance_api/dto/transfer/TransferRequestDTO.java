package com.marcoscondejr.conde_finance_api.dto.transfer;

import com.marcoscondejr.conde_finance_api.enums.TransferType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Conta para caixinha usa toSavingsId. Caixinha para conta usa fromSavingsId. Entre caixinhas usa os dois.
 * Conta para conta usa fromAccountId e toAccountId. A forma exigida por tipo é validada no TransferService.
 */
public record TransferRequestDTO(
        @NotNull(message = "O tipo de transferência é obrigatório")
        TransferType transferType,

        Long fromAccountId,

        Long toAccountId,

        Long fromSavingsId,

        Long toSavingsId,

        @NotNull(message = "A data da transferência é obrigatória")
        @PastOrPresent(message = "A data não pode ser maior que a data atual")
        LocalDate transferDate,

        @NotNull(message = "O valor é obrigatório")
        @DecimalMin(value = "0.01", message = "O valor deve ser maior que zero")
        @Digits(integer = 12, fraction = 2, message = "O valor deve ter no máximo 12 dígitos e 2 casas decimais")
        BigDecimal amount,

        @Size(max = 200, message = "O motivo precisa conter no máximo 200 caracteres")
        String reason
) {
}
