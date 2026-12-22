package com.marcoscondejr.conde_finance_api.service;

import com.marcoscondejr.conde_finance_api.dto.dashboard.DashboardResponseDTO;
import com.marcoscondejr.conde_finance_api.dto.dashboard.DashboardTotalsDTO;
import com.marcoscondejr.conde_finance_api.entity.Category;
import com.marcoscondejr.conde_finance_api.enums.CategoryType;
import com.marcoscondejr.conde_finance_api.repository.CategoryRepository;
import com.marcoscondejr.conde_finance_api.repository.TransactionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class DashboardService extends BaseService {

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    /**
     * Dados da tela inicial: totais do mês.
     * Receita e despesa seguem a regra do balanço mensal (crédito pelo mês da fatura, sem transferências)
     *
     * @param   month   Mês consultado
     *
     * @return  DashboardResponseDTO
     */
    public DashboardResponseDTO getDashboard(YearMonth month) {
        Long userId = this.getCurrentUserId();
        List<Category> categories = categoryRepository.findAllByUserId(userId);

        MonthTotals current = monthTotals(userId, month);

        BigDecimal revenue = sumByType(current.byCategory(), categories, CategoryType.REVENUE);
        BigDecimal expense = sumByType(current.byCategory(), categories, CategoryType.EXPENSE);

        return new DashboardResponseDTO(
                month,
                new DashboardTotalsDTO(revenue, expense, current.count())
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

    private static BigDecimal money(BigDecimal value) {
        return (value == null ? BigDecimal.ZERO : value).setScale(2, RoundingMode.HALF_UP);
    }

    private record MonthTotals(Map<Long, BigDecimal> byCategory, long count) {
    }
}
