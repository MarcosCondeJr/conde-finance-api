package com.marcoscondejr.conde_finance_api.repository;

import com.marcoscondejr.conde_finance_api.entity.Transfer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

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
}
