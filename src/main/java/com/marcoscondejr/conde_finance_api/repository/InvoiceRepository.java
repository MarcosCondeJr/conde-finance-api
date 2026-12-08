package com.marcoscondejr.conde_finance_api.repository;

import com.marcoscondejr.conde_finance_api.entity.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    Optional<Invoice> findByCreditCardIdAndReferenceMonth(Long creditCardId, LocalDate referenceMonth);

    Optional<Invoice> findByIdAndCreditCardUserId(Long id, Long userId);

    List<Invoice> findAllByCreditCardIdOrderByReferenceMonthDesc(Long creditCardId);

    boolean existsByCreditCardIdAndPaidAtIsNull(Long creditCardId);

    boolean existsByCreditCardId(Long creditCardId);
}
