package com.marcoscondejr.conde_finance_api.repository;

import com.marcoscondejr.conde_finance_api.entity.RecurringExpense;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RecurringExpenseRepository extends JpaRepository<RecurringExpense, Long> {

    List<RecurringExpense> findAllByUserIdOrderByIdAsc(Long userId);

    List<RecurringExpense> findAllByUserIdAndActiveTrue(Long userId);

    Optional<RecurringExpense> findByIdAndUserId(Long id, Long userId);

    boolean existsByAccountId(Long accountId);
}
