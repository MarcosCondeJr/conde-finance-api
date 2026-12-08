package com.marcoscondejr.conde_finance_api.repository;

import com.marcoscondejr.conde_finance_api.entity.CreditCard;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CreditCardRepository extends JpaRepository<CreditCard, Long> {
    List<CreditCard> findAllByUserIdOrderByIdAsc(Long userId);

    Optional<CreditCard> findByIdAndUserId(Long id, Long userId);

    boolean existsByAccountId(Long accountId);
}
