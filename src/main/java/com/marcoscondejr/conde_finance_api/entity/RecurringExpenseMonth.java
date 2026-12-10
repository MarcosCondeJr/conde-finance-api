package com.marcoscondejr.conde_finance_api.entity;

import com.marcoscondejr.conde_finance_api.enums.RecurringMonthStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

/**
 * Mês já processado de uma recorrência. Impede gerar o mesmo mês de novo, mesmo que o lançamento seja excluído
 */
@Entity
@Table(name = "recurring_expense_month")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")
public class RecurringExpenseMonth {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recurring_expense_id", nullable = false)
    private RecurringExpense recurringExpense;

    private LocalDate referenceMonth;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RecurringMonthStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transaction_id")
    private Transaction transaction;
}
