package com.marcoscondejr.conde_finance_api.repository;

import com.marcoscondejr.conde_finance_api.entity.Transfer;
import com.marcoscondejr.conde_finance_api.enums.TransferType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface TransferRepository extends JpaRepository<Transfer, Long> {

    List<Transfer> findAllByUserIdAndTransferDateBetweenOrderByTransferDateDescIdDesc(
            Long userId, LocalDate startDate, LocalDate endDate);

    Optional<Transfer> findByIdAndUserId(Long id, Long userId);

    boolean existsByFromAccountIdOrToAccountId(Long fromAccountId, Long toAccountId);

    boolean existsByFromSavingsIdOrToSavingsId(Long fromSavingsId, Long toSavingsId);

    @Query("""
            select coalesce(sum(t.amount), 0) from Transfer t
            where t.user.id = :userId and t.transferType = :type
            and t.transferDate between :start and :end
            """)
    BigDecimal sumByTypeInPeriod(@Param("userId") Long userId, @Param("type") TransferType type,
                                 @Param("start") LocalDate start, @Param("end") LocalDate end);
}
