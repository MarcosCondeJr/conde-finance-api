package com.marcoscondejr.conde_finance_api.service;

import com.marcoscondejr.conde_finance_api.dto.budget.BudgetRequestDTO;
import com.marcoscondejr.conde_finance_api.dto.budget.BudgetResponseDTO;
import com.marcoscondejr.conde_finance_api.entity.Category;
import com.marcoscondejr.conde_finance_api.entity.CategoryBudget;
import com.marcoscondejr.conde_finance_api.enums.CategoryType;
import com.marcoscondejr.conde_finance_api.exception.BusinessException;
import com.marcoscondejr.conde_finance_api.exception.ObjectNotFoundException;
import com.marcoscondejr.conde_finance_api.repository.CategoryBudgetRepository;
import com.marcoscondejr.conde_finance_api.repository.CategoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class BudgetService extends BaseService {

    @Autowired
    private CategoryBudgetRepository repository;

    @Autowired
    private CategoryRepository categoryRepository;

    /**
     * Limites que valem no mês, só das categorias que têm limite
     *
     * @param   month   Mês consultado
     *
     * @return  List<BudgetResponseDTO>
     */
    public List<BudgetResponseDTO> getBudgets(YearMonth month) {
        return effectiveBudgets(this.getCurrentUserId(), month.atDay(1)).values().stream()
                .filter(budget -> budget.getAmount() != null)
                .map(this::toDTO)
                .toList();
    }

    public List<BudgetResponseDTO> getHistory(Long categoryId) {
        Category category = findOwnedCategory(categoryId);

        return repository.findAllByCategoryIdOrderByStartMonthDesc(category.getId())
                .stream()
                .map(this::toDTO)
                .toList();
    }

    /**
     * Cria o limite que começa no mês informado, ou troca o valor se já existir um nesse mês
     *
     * @param   data    Categoria, mês inicial e valor (nulo = sem limite)
     *
     * @return  BudgetResponseDTO
     */
    @Transactional
    public BudgetResponseDTO saveBudget(BudgetRequestDTO data) {
        Category category = findOwnedCategory(data.categoryId());

        if (category.getCategoryType() != CategoryType.EXPENSE) {
            throw new BusinessException("Limite só pode ser definido para categoria de despesa");
        }

        LocalDate startMonth = data.startMonth().atDay(1);

        CategoryBudget budget = repository.findByCategoryIdAndStartMonth(category.getId(), startMonth)
                .orElseGet(() -> new CategoryBudget(null, category, startMonth, null));

        budget.setAmount(data.amount());

        return toDTO(repository.save(budget));
    }

    @Transactional
    public void deleteBudget(Long id) {
        CategoryBudget budget = repository.findByIdAndCategoryUserId(id, this.getCurrentUserId())
                .orElseThrow(() -> new ObjectNotFoundException("Limite não encontrado"));

        repository.delete(budget);
    }

    /**
     * Registro de limite que vale no mês, por categoria: o de início mais recente até o mês
     *
     * @param   userId  Usuário
     * @param   month   Primeiro dia do mês
     *
     * @return  Map com id da categoria e o registro vigente (valor pode ser nulo)
     */
    public Map<Long, CategoryBudget> effectiveBudgets(Long userId, LocalDate month) {
        Map<Long, CategoryBudget> byCategory = new LinkedHashMap<>();

        for (CategoryBudget budget : repository
                .findAllByCategoryUserIdAndStartMonthLessThanEqualOrderByStartMonthDesc(userId, month)) {
            byCategory.putIfAbsent(budget.getCategory().getId(), budget);
        }

        return byCategory;
    }

    private Category findOwnedCategory(Long id) {
        return categoryRepository.findByIdAndUserId(id, this.getCurrentUserId())
                .orElseThrow(() -> new ObjectNotFoundException("Categoria não encontrada"));
    }

    private BudgetResponseDTO toDTO(CategoryBudget budget) {
        return new BudgetResponseDTO(
                budget.getId(),
                budget.getCategory().getId(),
                budget.getCategory().getName(),
                YearMonth.from(budget.getStartMonth()),
                budget.getAmount()
        );
    }
}
