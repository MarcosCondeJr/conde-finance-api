package com.marcoscondejr.conde_finance_api.dto.transfer;

import com.marcoscondejr.conde_finance_api.enums.TransferType;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TransferResponseDTO(
        Long id,
        TransferType transferType,
        Long fromAccountId,
        Long toAccountId,
        Long fromSavingsId,
        Long toSavingsId,
        LocalDate transferDate,
        BigDecimal amount,
        String reason
) {
}
