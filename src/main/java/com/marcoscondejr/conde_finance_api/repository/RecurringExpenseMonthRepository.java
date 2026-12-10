package com.marcoscondejr.conde_finance_api.repository;

import com.marcoscondejr.conde_finance_api.entity.RecurringExpenseMonth;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface RecurringExpenseMonthRepository extends JpaRepository<RecurringExpenseMonth, Long> {

    boolean existsByRecurringExpenseIdAndReferenceMonth(Long recurringExpenseId, LocalDate referenceMonth);

    boolean existsByRecurringExpenseId(Long recurringExpenseId);

    Optional<RecurringExpenseMonth> findByRecurringExpenseIdAndReferenceMonth(Long recurringExpenseId, LocalDate referenceMonth);

    List<RecurringExpenseMonth> findAllByRecurringExpenseIdOrderByReferenceMonthDesc(Long recurringExpenseId);
}
