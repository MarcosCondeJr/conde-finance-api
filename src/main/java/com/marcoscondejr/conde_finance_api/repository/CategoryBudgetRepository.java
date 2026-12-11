package com.marcoscondejr.conde_finance_api.repository;

import com.marcoscondejr.conde_finance_api.entity.CategoryBudget;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface CategoryBudgetRepository extends JpaRepository<CategoryBudget, Long> {

    List<CategoryBudget> findAllByCategoryUserIdAndStartMonthLessThanEqualOrderByStartMonthDesc(
            Long userId, LocalDate month);

    List<CategoryBudget> findAllByCategoryIdOrderByStartMonthDesc(Long categoryId);

    Optional<CategoryBudget> findByCategoryIdAndStartMonth(Long categoryId, LocalDate startMonth);

    Optional<CategoryBudget> findByIdAndCategoryUserId(Long id, Long userId);
}
