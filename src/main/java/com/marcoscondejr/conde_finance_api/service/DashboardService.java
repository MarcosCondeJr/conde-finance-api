package com.marcoscondejr.conde_finance_api.service;

import com.marcoscondejr.conde_finance_api.dto.dashboard.DashboardAccountDTO;
import com.marcoscondejr.conde_finance_api.dto.dashboard.DashboardResponseDTO;
import com.marcoscondejr.conde_finance_api.dto.dashboard.DashboardTotalsDTO;
import com.marcoscondejr.conde_finance_api.dto.dashboard.MonthlySeriesItemDTO;
import com.marcoscondejr.conde_finance_api.dto.dashboard.TopExpenseCategoryDTO;
import com.marcoscondejr.conde_finance_api.entity.Account;
import com.marcoscondejr.conde_finance_api.entity.Category;
import com.marcoscondejr.conde_finance_api.enums.CategoryType;
import com.marcoscondejr.conde_finance_api.repository.AccountRepository;
import com.marcoscondejr.conde_finance_api.repository.CategoryRepository;
import com.marcoscondejr.conde_finance_api.repository.TransactionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class DashboardService extends BaseService {

    static final int SERIES_MONTHS = 6;
    static final int TOP_CATEGORIES = 5;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private AccountRepository accountRepository;

    /**
     * Dados da tela inicial: totais do mês, série de 6 meses, saldos das contas e maiores despesas.
     * Receita e despesa seguem a regra do balanço mensal (crédito pelo mês da fatura, sem transferências)
     *
     * @param   month   Mês consultado
     *
     * @return  DashboardResponseDTO
     */
    public DashboardResponseDTO getDashboard(YearMonth month) {
        Long userId = this.getCurrentUserId();
        List<Category> categories = categoryRepository.findAllByUserId(userId);

        List<MonthlySeriesItemDTO> series = new ArrayList<>();
        MonthTotals current = null;

        for (YearMonth item : seriesMonths(month)) {
            MonthTotals totals = monthTotals(userId, item);
            series.add(seriesItem(item, totals.byCategory(), categories));
            if (item.equals(month)) current = totals;
        }

        BigDecimal revenue = sumByType(current.byCategory(), categories, CategoryType.REVENUE);
        BigDecimal expense = sumByType(current.byCategory(), categories, CategoryType.EXPENSE);

        return new DashboardResponseDTO(
                month,
                new DashboardTotalsDTO(revenue, expense, current.count()),
                series,
                accounts(userId),
                topExpenseCategories(current.byCategory(), categories, expense)
        );
    }

    private MonthTotals monthTotals(Long userId, YearMonth month) {
        Map<Long, BigDecimal> byCategory = new HashMap<>();
        long count = 0;

        for (Object[] row : transactionRepository.sumByCategoryInMonth(userId, month.atDay(1), month.atEndOfMonth())) {
            byCategory.put((Long) row[0], (BigDecimal) row[1]);
            count += (Long) row[2];
        }

        return new MonthTotals(byCategory, count);
    }

    private List<DashboardAccountDTO> accounts(Long userId) {
        return accountRepository.findAllByUserIdOrderByIdAsc(userId).stream()
                .map(DashboardService::toAccountDTO)
                .toList();
    }

    private static DashboardAccountDTO toAccountDTO(Account account) {
        return new DashboardAccountDTO(
                account.getId(),
                account.getDescription(),
                account.getBank().getName(),
                money(account.getBalance()),
                money(account.getSavingsBalance()),
                account.isActive()
        );
    }

    /**
     * Os 6 meses da série, do mais antigo ao mês consultado
     */
    static List<YearMonth> seriesMonths(YearMonth month) {
        List<YearMonth> months = new ArrayList<>();
        for (int i = SERIES_MONTHS - 1; i >= 0; i--) {
            months.add(month.minusMonths(i));
        }
        return months;
    }

    static MonthlySeriesItemDTO seriesItem(YearMonth month, Map<Long, BigDecimal> byCategory,
                                           Collection<Category> categories) {
        return new MonthlySeriesItemDTO(
                month,
                sumByType(byCategory, categories, CategoryType.REVENUE),
                sumByType(byCategory, categories, CategoryType.EXPENSE)
        );
    }

    /**
     * Soma os totais das categorias de um tipo. Igual ao balanço mensal: o que não é despesa conta como receita
     */
    static BigDecimal sumByType(Map<Long, BigDecimal> byCategory, Collection<Category> categories, CategoryType type) {
        BigDecimal sum = BigDecimal.ZERO;

        for (Category category : categories) {
            boolean isExpense = category.getCategoryType() == CategoryType.EXPENSE;
            if (isExpense != (type == CategoryType.EXPENSE)) continue;

            sum = sum.add(byCategory.getOrDefault(category.getId(), BigDecimal.ZERO));
        }

        return money(sum);
    }

    /**
     * Até 5 categorias de despesa com total maior que zero, da maior para a menor, com percentual sobre a despesa do mês
     */
    static List<TopExpenseCategoryDTO> topExpenseCategories(Map<Long, BigDecimal> byCategory,
                                                            Collection<Category> categories, BigDecimal expense) {
        if (expense.signum() <= 0) return List.of();

        return categories.stream()
                .filter(category -> category.getCategoryType() == CategoryType.EXPENSE)
                .filter(category -> byCategory.getOrDefault(category.getId(), BigDecimal.ZERO).signum() > 0)
                .map(category -> {
                    BigDecimal total = money(byCategory.get(category.getId()));
                    BigDecimal percent = total.multiply(BigDecimal.valueOf(100)).divide(expense, 2, RoundingMode.HALF_UP);
                    return new TopExpenseCategoryDTO(category.getId(), category.getName(), total, percent);
                })
                .sorted(Comparator.comparing(TopExpenseCategoryDTO::total, Comparator.reverseOrder())
                        .thenComparing(TopExpenseCategoryDTO::name, Comparator.nullsLast(Comparator.naturalOrder())))
                .limit(TOP_CATEGORIES)
                .toList();
    }

    private static BigDecimal money(BigDecimal value) {
        return (value == null ? BigDecimal.ZERO : value).setScale(2, RoundingMode.HALF_UP);
    }

    private record MonthTotals(Map<Long, BigDecimal> byCategory, long count) {
    }
}
