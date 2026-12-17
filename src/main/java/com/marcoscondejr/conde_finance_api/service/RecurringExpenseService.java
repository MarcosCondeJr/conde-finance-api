package com.marcoscondejr.conde_finance_api.service;

import com.marcoscondejr.conde_finance_api.dto.recurring.RecurringExpenseMonthResponseDTO;
import com.marcoscondejr.conde_finance_api.dto.recurring.RecurringExpenseRequestDTO;
import com.marcoscondejr.conde_finance_api.entity.RecurringExpenseMonth;
import com.marcoscondejr.conde_finance_api.enums.RecurringMonthStatus;
import com.marcoscondejr.conde_finance_api.repository.RecurringExpenseMonthRepository;
import com.marcoscondejr.conde_finance_api.dto.recurring.RecurringExpenseResponseDTO;
import com.marcoscondejr.conde_finance_api.dto.recurring.RecurringExpenseUpdateDTO;
import com.marcoscondejr.conde_finance_api.dto.transaction.TransactionResponseDTO;
import com.marcoscondejr.conde_finance_api.entity.Account;
import com.marcoscondejr.conde_finance_api.entity.Category;
import com.marcoscondejr.conde_finance_api.entity.RecurringExpense;
import com.marcoscondejr.conde_finance_api.entity.Transaction;
import com.marcoscondejr.conde_finance_api.enums.CategoryType;
import com.marcoscondejr.conde_finance_api.enums.PaymentMethod;
import com.marcoscondejr.conde_finance_api.exception.BusinessException;
import com.marcoscondejr.conde_finance_api.exception.ObjectNotFoundException;
import com.marcoscondejr.conde_finance_api.mapper.TransactionMapper;
import com.marcoscondejr.conde_finance_api.repository.AccountRepository;
import com.marcoscondejr.conde_finance_api.repository.CategoryRepository;
import com.marcoscondejr.conde_finance_api.repository.RecurringExpenseRepository;
import com.marcoscondejr.conde_finance_api.repository.TransactionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class RecurringExpenseService extends BaseService {

    @Autowired
    private RecurringExpenseRepository repository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private RecurringExpenseMonthRepository monthRepository;

    @Autowired
    private TransactionMapper transactionMapper;

    public List<RecurringExpenseResponseDTO> getRecurringExpenses() {
        return repository.findAllByUserIdOrderByIdAsc(this.getCurrentUserId())
                .stream()
                .map(this::toDTO)
                .toList();
    }

    @Transactional
    public RecurringExpenseResponseDTO saveRecurringExpense(RecurringExpenseRequestDTO data) {
        if (data.endMonth() != null && data.endMonth().isBefore(data.startMonth())) {
            throw new BusinessException("O mês final não pode ser anterior ao mês inicial");
        }

        RecurringExpense recurring = new RecurringExpense();
        recurring.setUser(this.getCurrentUser());
        recurring.setDescription(data.description());
        recurring.setAmount(data.amount());
        recurring.setCategory(findOwnedExpenseCategory(data.categoryId()));
        recurring.setAccount(findOwnedActiveAccount(data.accountId()));
        recurring.setDueDay(data.dueDay());
        recurring.setStartMonth(data.startMonth().atDay(1));
        recurring.setEndMonth(data.endMonth() != null ? data.endMonth().atDay(1) : null);
        recurring.setActive(true);

        return toDTO(repository.save(recurring));
    }

    /**
     * Atualiza uma recorrência. Valor alterado vale só para os meses ainda não gerados
     *
     * @param   id      Id da recorrência
     * @param   data    Dados a serem atualizados
     *
     * @return  RecurringExpenseResponseDTO
     */
    @Transactional
    public RecurringExpenseResponseDTO updateRecurringExpense(Long id, RecurringExpenseUpdateDTO data) {
        RecurringExpense recurring = findOwnedRecurring(id);

        if (data.description() != null) recurring.setDescription(data.description());
        if (data.amount() != null) recurring.setAmount(data.amount());
        if (data.categoryId() != null) recurring.setCategory(findOwnedExpenseCategory(data.categoryId()));
        if (data.dueDay() != null) recurring.setDueDay(data.dueDay());
        if (data.active() != null) recurring.setActive(data.active());

        if (data.endMonth() != null) {
            if (data.endMonth().isBefore(YearMonth.from(recurring.getStartMonth()))) {
                throw new BusinessException("O mês final não pode ser anterior ao mês inicial");
            }
            recurring.setEndMonth(data.endMonth().atDay(1));
        }

        return toDTO(repository.save(recurring));
    }

    /**
     * Exclui uma recorrência que nunca gerou lançamento. Se já gerou, só é desativada, para preservar o histórico
     *
     * @param   id  Id da recorrência
     *
     * @return  Optional com a recorrência desativada, ou vazio quando foi excluída
     */
    @Transactional
    public Optional<RecurringExpenseResponseDTO> deleteRecurringExpense(Long id) {
        RecurringExpense recurring = findOwnedRecurring(id);

        if (monthRepository.existsByRecurringExpenseId(id)) {
            recurring.setActive(false);
            return Optional.of(toDTO(repository.save(recurring)));
        }

        repository.delete(recurring);
        return Optional.empty();
    }

    /**
     * Gera o lançamento de cada recorrência ativa no mês informado. Mês já processado (gerado, pulado ou com
     * lançamento excluído) não é gerado de novo. Mês futuro é recusado para não debitar o saldo antes da hora.
     * Se uma conta não tiver saldo, nada é gerado.
     *
     * @param   month   Mês de referência
     *
     * @return  List<TransactionResponseDTO> com os lançamentos criados
     */
    @Transactional
    public List<TransactionResponseDTO> generate(YearMonth month) {
        if (month.isAfter(YearMonth.now())) {
            throw new BusinessException("Não é possível gerar lançamentos de mês futuro");
        }

        LocalDate referenceMonth = month.atDay(1);
        List<TransactionResponseDTO> generated = new ArrayList<>();

        for (RecurringExpense recurring : repository.findAllByUserIdAndActiveTrue(this.getCurrentUserId())) {
            if (!valeNoMes(recurring, referenceMonth)) continue;
            if (monthRepository.existsByRecurringExpenseIdAndReferenceMonth(recurring.getId(), referenceMonth)) {
                continue;
            }

            Account account = recurring.getAccount();

            if (!account.isActive()) {
                throw new BusinessException("Conta inativa na recorrência: " + recurring.getDescription());
            }

            if (account.hasInsufficientBalance(recurring.getAmount())) {
                throw new BusinessException(
                        "Saldo insuficiente na conta para gerar a recorrência: " + recurring.getDescription());
            }

            account.setBalance(account.getBalance().subtract(recurring.getAmount()));

            Transaction transaction = new Transaction();
            transaction.setAccount(account);
            transaction.setCategory(recurring.getCategory());
            transaction.setTransactionDate(month.atDay(recurring.getDueDay()));
            transaction.setDescription(recurring.getDescription());
            transaction.setAmount(recurring.getAmount());
            transaction.setPaymentMethod(PaymentMethod.DEBIT);

            Transaction saved = transactionRepository.save(transaction);
            monthRepository.save(new RecurringExpenseMonth(
                    null, recurring, referenceMonth, RecurringMonthStatus.GENERATED, saved));

            generated.add(transactionMapper.toDTO(saved));
        }

        return generated;
    }

    /**
     * Lista os meses já processados de uma recorrência
     *
     * @param   id  Id da recorrência
     *
     * @return  List<RecurringExpenseMonthResponseDTO>
     */
    public List<RecurringExpenseMonthResponseDTO> getMonths(Long id) {
        RecurringExpense recurring = findOwnedRecurring(id);

        return monthRepository.findAllByRecurringExpenseIdOrderByReferenceMonthDesc(recurring.getId())
                .stream()
                .map(this::toMonthDTO)
                .toList();
    }

    /**
     * Pula um mês da recorrência sem gerar lançamento. Aceita mês futuro, porque não mexe no saldo
     *
     * @param   id      Id da recorrência
     * @param   month   Mês a ser pulado
     *
     * @return  RecurringExpenseMonthResponseDTO
     */
    @Transactional
    public RecurringExpenseMonthResponseDTO skip(Long id, YearMonth month) {
        RecurringExpense recurring = findOwnedRecurring(id);
        LocalDate referenceMonth = month.atDay(1);

        if (!recurring.isActive()) {
            throw new BusinessException("Recorrência inativa");
        }

        if (!valeNoMes(recurring, referenceMonth)) {
            throw new BusinessException("O mês está fora do período da recorrência");
        }

        if (monthRepository.existsByRecurringExpenseIdAndReferenceMonth(id, referenceMonth)) {
            throw new BusinessException("Esse mês já foi processado");
        }

        RecurringExpenseMonth skipped = monthRepository.save(new RecurringExpenseMonth(
                null, recurring, referenceMonth, RecurringMonthStatus.SKIPPED, null));

        return toMonthDTO(skipped);
    }

    /**
     * Reabre um mês pulado ou com lançamento excluído, para o próximo generate gerar de novo.
     * Mês com lançamento existente não reabre: o lançamento precisa ser excluído antes
     *
     * @param   id      Id da recorrência
     * @param   month   Mês a ser reaberto
     */
    @Transactional
    public void reopen(Long id, YearMonth month) {
        RecurringExpense recurring = findOwnedRecurring(id);

        RecurringExpenseMonth processed = monthRepository
                .findByRecurringExpenseIdAndReferenceMonth(recurring.getId(), month.atDay(1))
                .orElseThrow(() -> new ObjectNotFoundException("Esse mês ainda não foi processado"));

        if (processed.getTransaction() != null) {
            throw new BusinessException("O lançamento desse mês ainda existe. Exclua o lançamento antes de reabrir");
        }

        monthRepository.delete(processed);
    }

    /**
     * Soma das recorrências ativas no mês que ainda não foram geradas nem puladas
     *
     * @param   referenceMonth  Primeiro dia do mês
     *
     * @return  BigDecimal
     */
    public BigDecimal pendingTotal(LocalDate referenceMonth) {
        return repository.findAllByUserIdAndActiveTrue(this.getCurrentUserId()).stream()
                .filter(recurring -> valeNoMes(recurring, referenceMonth))
                .filter(recurring -> !monthRepository
                        .existsByRecurringExpenseIdAndReferenceMonth(recurring.getId(), referenceMonth))
                .map(RecurringExpense::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private boolean valeNoMes(RecurringExpense recurring, LocalDate referenceMonth) {
        if (recurring.getStartMonth().isAfter(referenceMonth)) return false;
        return recurring.getEndMonth() == null || !recurring.getEndMonth().isBefore(referenceMonth);
    }

    private RecurringExpenseMonthResponseDTO toMonthDTO(RecurringExpenseMonth processed) {
        String status;

        if (processed.getStatus() == RecurringMonthStatus.SKIPPED) {
            status = "SKIPPED";
        } else {
            status = processed.getTransaction() != null ? "GENERATED" : "REMOVED";
        }

        return new RecurringExpenseMonthResponseDTO(
                processed.getRecurringExpense().getId(),
                YearMonth.from(processed.getReferenceMonth()),
                status,
                processed.getTransaction() != null ? processed.getTransaction().getId() : null
        );
    }

    private RecurringExpense findOwnedRecurring(Long id) {
        return repository.findByIdAndUserId(id, this.getCurrentUserId())
                .orElseThrow(() -> new ObjectNotFoundException("Recorrência não encontrada"));
    }

    private Category findOwnedExpenseCategory(Long categoryId) {
        Category category = categoryRepository.findByIdAndUserId(categoryId, this.getCurrentUserId())
                .orElseThrow(() -> new ObjectNotFoundException("Categoria não encontrada"));

        if (category.getCategoryType() != CategoryType.EXPENSE) {
            throw new BusinessException("Despesa recorrente precisa de categoria de despesa");
        }

        return category;
    }

    private Account findOwnedActiveAccount(Long accountId) {
        Account account = accountRepository.findByIdAndUserId(accountId, this.getCurrentUserId())
                .orElseThrow(() -> new ObjectNotFoundException("Conta não encontrada"));

        if (!account.isActive()) {
            throw new BusinessException("Conta inativa");
        }

        return account;
    }

    private RecurringExpenseResponseDTO toDTO(RecurringExpense recurring) {
        return new RecurringExpenseResponseDTO(
                recurring.getId(),
                recurring.getDescription(),
                recurring.getAmount(),
                recurring.getCategory().getId(),
                recurring.getAccount().getId(),
                recurring.getDueDay(),
                YearMonth.from(recurring.getStartMonth()),
                recurring.getEndMonth() != null ? YearMonth.from(recurring.getEndMonth()) : null,
                recurring.isActive()
        );
    }
}
