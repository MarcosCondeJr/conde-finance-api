package com.marcoscondejr.conde_finance_api.dto.creditcard;

import com.marcoscondejr.conde_finance_api.dto.account.AccountResponseDTO;

public record CreditCardResponseDTO(
        Long id,
        String description,
        AccountResponseDTO account,
        int closingDay,
        int dueDay,
        boolean active
) {
}
