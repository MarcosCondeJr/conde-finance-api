package com.marcoscondejr.conde_finance_api.dto.transaction;

import com.marcoscondejr.conde_finance_api.dto.account.AccountResponseDTO;
import com.marcoscondejr.conde_finance_api.dto.category.CategoryResponseDTO;
import com.marcoscondejr.conde_finance_api.enums.CategoryType;
import com.marcoscondejr.conde_finance_api.enums.PaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TransactionResponseDTO(
        Long id,

        AccountResponseDTO account,

        Long creditCardId,

        Long invoiceId,

        CategoryResponseDTO category,

        LocalDate transactionDate,

        String description,

        CategoryType transactionType,

        PaymentMethod paymentMethod,

        BigDecimal amount,

        String installmentGroupId,

        Integer installmentNumber,

        Integer installmentCount
) {
}
