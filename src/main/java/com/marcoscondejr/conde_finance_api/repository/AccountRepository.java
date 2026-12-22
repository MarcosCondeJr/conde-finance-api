package com.marcoscondejr.conde_finance_api.repository;

import com.marcoscondejr.conde_finance_api.entity.Account;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AccountRepository extends JpaRepository<Account, Long>, JpaSpecificationExecutor<Account> {
    Page<Account> findAllByUserId(Pageable pageable, Long userId);
    Boolean existsByBankIdAndUserId(Long bankId, Long UserId);
    Boolean existsByBankIdAndUserIdAndIdNot(Long bankId, Long userId, Long id);
    List<Account> findAllByActiveAndUserId(boolean active, Long userId);
    Optional<Account> findByIdAndUserId(Long id, Long userId);

    @EntityGraph(attributePaths = "bank")
    List<Account> findAllByUserIdOrderByIdAsc(Long userId);
}
