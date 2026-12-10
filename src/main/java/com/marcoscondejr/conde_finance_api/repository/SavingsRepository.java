package com.marcoscondejr.conde_finance_api.repository;

import com.marcoscondejr.conde_finance_api.entity.Savings;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SavingsRepository extends JpaRepository<Savings, Long> {

    List<Savings> findAllByAccountUserIdOrderByIdAsc(Long userId);

    List<Savings> findAllByAccountIdAndAccountUserIdOrderByIdAsc(Long accountId, Long userId);

    Optional<Savings> findByIdAndAccountUserId(Long id, Long userId);

    boolean existsByAccountIdAndName(Long accountId, String name);

    boolean existsByAccountIdAndNameAndIdNot(Long accountId, String name, Long id);

    boolean existsByAccountId(Long accountId);
}
