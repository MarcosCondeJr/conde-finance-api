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
}
