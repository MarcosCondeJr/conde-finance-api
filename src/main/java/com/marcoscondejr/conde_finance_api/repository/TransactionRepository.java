package com.marcoscondejr.conde_finance_api.repository;

import com.marcoscondejr.conde_finance_api.entity.Transaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long>, JpaSpecificationExecutor<Transaction> {

    Page<Transaction> findByAccountUserId(Pageable pageable, Long userId);

    List<Transaction> findByAccountId(Long accountId);

    List<Transaction> findByInvoiceIdOrderByTransactionDateAscIdAsc(Long invoiceId);

    boolean existsByCreditCardId(Long creditCardId);

    List<Transaction> findByInstallmentGroupId(String installmentGroupId);

    @Query("""
            select t from Transaction t
            left join t.account a
            left join t.creditCard c
            where t.id = :id
            and (a.user.id = :userId or c.user.id = :userId)
            """)
    Optional<Transaction> findOwnedById(@Param("id") Long id, @Param("userId") Long userId);

    @Query("select coalesce(sum(t.amount), 0) from Transaction t where t.invoice.id = :invoiceId")
    BigDecimal sumAmountByInvoiceId(@Param("invoiceId") Long invoiceId);

    /**
     * Total do mês por categoria. Com fatura, vale o mês da fatura; sem fatura, a data do lançamento.
     * A contagem usa a mesma regra, para o dashboard não repetir a consulta
     *
     * @return  Lista de [id da categoria, total, quantidade de lançamentos]
     */
    @Query("""
            select t.category.id, sum(t.amount), count(t) from Transaction t
            left join t.account a
            left join t.creditCard c
            left join t.invoice i
            where (a.user.id = :userId or c.user.id = :userId)
            and ((i.id is not null and i.referenceMonth = :month)
                or (i.id is null and t.transactionDate between :month and :lastDay))
            group by t.category.id
            """)
    List<Object[]> sumByCategoryInMonth(
            @Param("userId") Long userId, @Param("month") LocalDate month, @Param("lastDay") LocalDate lastDay);
}
