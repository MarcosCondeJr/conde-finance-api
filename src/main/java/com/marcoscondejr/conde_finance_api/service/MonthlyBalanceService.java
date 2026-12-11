package com.marcoscondejr.conde_finance_api.service;

import com.marcoscondejr.conde_finance_api.dto.balance.CategoryBalanceDTO;
import com.marcoscondejr.conde_finance_api.dto.balance.MonthlyBalanceResponseDTO;
import com.marcoscondejr.conde_finance_api.entity.Category;
import com.marcoscondejr.conde_finance_api.entity.CategoryBudget;
import com.marcoscondejr.conde_finance_api.enums.CategoryType;
import com.marcoscondejr.conde_finance_api.enums.TransferType;
import com.marcoscondejr.conde_finance_api.repository.CategoryRepository;
import com.marcoscondejr.conde_finance_api.repository.TransactionRepository;
import com.marcoscondejr.conde_finance_api.repository.TransferRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class MonthlyBalanceService extends BaseService {

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private TransferRepository transferRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private BudgetService budgetService;

    @Autowired
    private RecurringExpenseService recurringExpenseService;

    /**
     * Balanço do mês: receitas, despesas (crédito pelo mês da fatura), caixinhas, recorrências pendentes e limites
     *
     * @param   month   Mês consultado
     *
     * @return  MonthlyBalanceResponseDTO
     */
    public MonthlyBalanceResponseDTO getBalance(YearMonth month) {
        Long userId = this.getCurrentUserId();
        LocalDate first = month.atDay(1);
        LocalDate last = month.atEndOfMonth();

        Map<Long, BigDecimal> totals = new HashMap<>();
        for (Object[] row : transactionRepository.sumByCategoryInMonth(userId, first, last)) {
            totals.put((Long) row[0], (BigDecimal) row[1]);
        }

        Map<Long, CategoryBudget> budgets = budgetService.effectiveBudgets(userId, first);

        BigDecimal revenue = BigDecimal.ZERO;
        BigDecimal expense = BigDecimal.ZERO;
        List<CategoryBalanceDTO> categories = new ArrayList<>();

        for (Category category : categoryRepository.findAllByUserId(userId)) {
            BigDecimal total = totals.getOrDefault(category.getId(), BigDecimal.ZERO);
            boolean isExpense = category.getCategoryType() == CategoryType.EXPENSE;

            CategoryBudget budget = isExpense ? budgets.get(category.getId()) : null;
            BigDecimal limit = budget != null ? budget.getAmount() : null;

            if (total.signum() == 0 && limit == null) continue;

            if (isExpense) expense = expense.add(total);
            else revenue = revenue.add(total);

            categories.add(categoryBalance(category, total, limit));
        }

        categories.sort(Comparator.comparing(CategoryBalanceDTO::categoryType)
                .thenComparing(CategoryBalanceDTO::total, Comparator.reverseOrder()));

        BigDecimal saved = transferRepository.sumByTypeInPeriod(userId, TransferType.ACCOUNT_TO_SAVINGS, first, last);
        BigDecimal withdrawn = transferRepository.sumByTypeInPeriod(userId, TransferType.SAVINGS_TO_ACCOUNT, first, last);
        BigDecimal pending = recurringExpenseService.pendingTotal(first);

        BigDecimal result = revenue.subtract(expense);
        BigDecimal freeToSpend = result.add(withdrawn).subtract(saved).subtract(pending);

        return new MonthlyBalanceResponseDTO(
                month, revenue, expense, result, saved, withdrawn, pending, freeToSpend, categories);
    }

    private CategoryBalanceDTO categoryBalance(Category category, BigDecimal total, BigDecimal limit) {
        BigDecimal remaining = null;
        BigDecimal percentUsed = null;
        boolean overLimit = false;

        if (limit != null) {
            remaining = limit.subtract(total);
            overLimit = remaining.signum() < 0;

            if (limit.signum() > 0) {
                percentUsed = total.multiply(BigDecimal.valueOf(100)).divide(limit, 2, RoundingMode.HALF_UP);
            }
        }

        return new CategoryBalanceDTO(category.getId(), category.getName(), category.getCategoryType(),
                total, limit, remaining, percentUsed, overLimit);
    }
}
