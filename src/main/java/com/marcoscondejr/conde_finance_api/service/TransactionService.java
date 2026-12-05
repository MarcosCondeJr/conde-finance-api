package com.marcoscondejr.conde_finance_api.service;

import com.marcoscondejr.conde_finance_api.specification.TransactionSpecification;
import com.marcoscondejr.conde_finance_api.dto.transaction.TransactionFilter;
import com.marcoscondejr.conde_finance_api.dto.transaction.TransactionRequestDTO;
import com.marcoscondejr.conde_finance_api.dto.transaction.TransactionResponseDTO;
import com.marcoscondejr.conde_finance_api.dto.transaction.TransactionUpdateDTO;
import com.marcoscondejr.conde_finance_api.entity.Account;
import com.marcoscondejr.conde_finance_api.entity.Category;
import com.marcoscondejr.conde_finance_api.entity.CreditCard;
import com.marcoscondejr.conde_finance_api.entity.Invoice;
import com.marcoscondejr.conde_finance_api.entity.Transaction;
import com.marcoscondejr.conde_finance_api.enums.CategoryType;
import com.marcoscondejr.conde_finance_api.enums.PaymentMethod;
import com.marcoscondejr.conde_finance_api.exception.BusinessException;
import com.marcoscondejr.conde_finance_api.exception.ObjectNotFoundException;
import com.marcoscondejr.conde_finance_api.mapper.TransactionMapper;
import com.marcoscondejr.conde_finance_api.repository.AccountRepository;
import com.marcoscondejr.conde_finance_api.repository.CategoryRepository;
import com.marcoscondejr.conde_finance_api.repository.CreditCardRepository;
import com.marcoscondejr.conde_finance_api.repository.TransactionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class TransactionService extends BaseService {

    @Autowired
    private TransactionRepository repository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private CreditCardRepository creditCardRepository;

    @Autowired
    private InvoiceService invoiceService;

    @Autowired
    private TransactionMapper transactionMapper;

    /**
     * Lista as transações de um determinado usuário
     *
     * @return  List<TransactionResponseDTO>
     */
    public Page<TransactionResponseDTO> getTransactions(TransactionFilter filter, Pageable pageable) {
        Long userId = this.getCurrentUserId();

        Specification<Transaction> spec = TransactionSpecification.withFilters(userId, filter);

        Page<Transaction> transactions = repository.findAll(spec, pageable);

        return transactions.map(transactionMapper::toDTO);
    }

    /**
     * Salva uma nova Transação. No crédito, o lançamento vai para a fatura do cartão e não mexe no saldo
     *
     * @param   data    Dados para salvar a transação
     *
     * @return  TransactionResponseDTO
     */
    @Transactional
    public TransactionResponseDTO saveTransaction(TransactionRequestDTO data) {
        Long userId = this.getCurrentUserId();

        Category category = this.categoryRepository.findByIdAndUserId(data.categoryId(), userId)
                .orElseThrow(() -> new ObjectNotFoundException("Categoria não encontrada"));

        if (data.transactionType() != category.getCategoryType()) {
            throw new BusinessException(
                    "O tipo de transação informado não é compativel com o tipo de categoria");
        }

        if (data.paymentMethod() == PaymentMethod.CREDIT) {
            return salvarNoCredito(data, category, userId);
        }

        if (data.installments() != null && data.installments() > 1) {
            throw new BusinessException("Somente compra no crédito pode ser parcelada");
        }

        Transaction transaction = novoLancamento(data, category);
        vincularAConta(transaction, data, userId);

        return transactionMapper.toDTO(this.repository.save(transaction));
    }

    /**
     * Atualiza uma determinada transação. Lançamento no crédito muda de fatura quando a data muda.
     * Parcela de compra parcelada altera a descrição e a categoria do grupo inteiro
     *
     * @param   id      Id da transação a ser atualizada
     * @param   data    Dados a ser atualizados
     *
     * @return  TransactionResponseDTO
     */
    @Transactional
    public TransactionResponseDTO updateTransaction(Long id, TransactionUpdateDTO data) {
        Transaction transaction = this.findOwnedTransaction(id);

        if (transaction.getInstallmentGroupId() != null) {
            return atualizarParcelamento(transaction, data);
        }

        boolean isCardTransaction = transaction.getCreditCard() != null;
        Invoice currentInvoice = transaction.getInvoice();

        if (isCardTransaction) {
            invoiceService.assertNotPaid(currentInvoice);
        }

        if (data.paymentMethod() != null && data.paymentMethod() != transaction.getPaymentMethod()
                && (isCardTransaction || data.paymentMethod() == PaymentMethod.CREDIT)) {
            throw new BusinessException(
                    "Não é possível trocar o método de pagamento de ou para crédito. Crie um novo lançamento");
        }

        BigDecimal oldAmount = transaction.getAmount();
        CategoryType oldType = transaction.getTransactionType();

        if (data.transactionDate() != null) transaction.setTransactionDate(data.transactionDate());
        if (data.description() != null) transaction.setDescription(data.description());
        if (data.paymentMethod() != null) transaction.setPaymentMethod(data.paymentMethod());
        if (data.transactionType() != null) transaction.setTransactionType(data.transactionType());
        if (data.amount() != null) transaction.setAmount(data.amount());

        if (data.categoryId() != null &&
                !Objects.equals(data.categoryId(), transaction.getCategory().getId()))
        {
            Category category = this.categoryRepository
                    .findByIdAndUserId(data.categoryId(), this.getCurrentUserId())
                    .orElseThrow(() -> new ObjectNotFoundException("Categoria não encontrada"));

            transaction.setCategory(category);
        }

        if (transaction.getCategory() != null && transaction.getTransactionType() != null ) {
            if (transaction.getCategory().getCategoryType() != transaction.getTransactionType()) {
                throw new BusinessException(
                        "O tipo de transação informado não é compativel com o tipo de categoria");
            }
        }

        Invoice targetInvoice = null;

        if (isCardTransaction) {
            if (transaction.getTransactionType() != CategoryType.EXPENSE) {
                throw new BusinessException("Lançamento no crédito deve ser despesa");
            }

            targetInvoice = invoiceService.findOrCreate(transaction.getCreditCard(), transaction.getTransactionDate());
            invoiceService.assertNotPaid(targetInvoice);
            transaction.setInvoice(targetInvoice);
        } else {
            ajustarSaldo(transaction, oldAmount, oldType);
        }

        Transaction updateTransaction = repository.save(transaction);

        if (isCardTransaction) {
            invoiceService.recalculateTotal(currentInvoice);

            if (!Objects.equals(currentInvoice, targetInvoice)) {
                invoiceService.recalculateTotal(targetInvoice);
            }
        }

        return transactionMapper.toDTO(updateTransaction);
    }

    /**
     * Exclui uma determinada transação. Parcela de compra parcelada exclui o grupo inteiro
     *
     * @param   id  Id da transação
     */
    @Transactional
    public void deleteTransaction(Long id) {
        Transaction transaction = this.findOwnedTransaction(id);

        if (transaction.getInstallmentGroupId() != null) {
            excluirParcelamento(transaction);
            return;
        }

        if (transaction.getCreditCard() != null) {
            Invoice invoice = transaction.getInvoice();
            invoiceService.assertNotPaid(invoice);

            repository.delete(transaction);
            invoiceService.recalculateTotal(invoice);
            return;
        }

        Account account = transaction.getAccount();

        if (transaction.getTransactionType() == CategoryType.REVENUE) {

            BigDecimal newBalance = account.getBalance().subtract(transaction.getAmount());

            if (newBalance.compareTo(BigDecimal.ZERO) < 0) {
                throw new BusinessException("Não é possivel excluir a transação, pois o saldo ficará negativo");
            }

            account.setBalance(newBalance);
        } else {
           account.setBalance(account.getBalance().add(transaction.getAmount()));
        }

        repository.delete(transaction);
    }

    /**
     * Salva a compra no crédito. Com mais de uma parcela, cria um lançamento por parcela, cada uma
     * na fatura da sua data
     *
     * @param   data        Dados informados na requisição
     * @param   category    Categoria da compra
     * @param   userId      Id do usuário logado
     *
     * @return  TransactionResponseDTO da primeira parcela
     */
    private TransactionResponseDTO salvarNoCredito(TransactionRequestDTO data, Category category, Long userId) {
        if (data.accountId() != null) {
            throw new BusinessException("Lançamento no crédito não usa conta. Informe apenas o cartão");
        }

        if (data.creditCardId() == null) {
            throw new BusinessException("O cartão é obrigatório para pagamento no crédito");
        }

        if (data.transactionType() != CategoryType.EXPENSE) {
            throw new BusinessException("Lançamento no crédito deve ser despesa");
        }

        CreditCard card = this.creditCardRepository.findByIdAndUserId(data.creditCardId(), userId)
                .orElseThrow(() -> new ObjectNotFoundException("Cartão não encontrado"));

        if (!card.isActive()) {
            throw new BusinessException("Cartão inativo");
        }

        int parcelas = data.installments() != null ? data.installments() : 1;
        String grupo = parcelas > 1 ? UUID.randomUUID().toString() : null;
        List<BigDecimal> valores = dividirValor(data.amount(), parcelas);

        Transaction primeira = null;
        Set<Invoice> faturas = new LinkedHashSet<>();

        for (int i = 0; i < parcelas; i++) {
            LocalDate dataParcela = data.transactionDate().plusMonths(i);

            Invoice fatura = invoiceService.findOrCreate(card, dataParcela);
            invoiceService.assertNotPaid(fatura);

            Transaction parcela = novoLancamento(data, category);
            parcela.setTransactionDate(dataParcela);
            parcela.setAmount(valores.get(i));
            parcela.setCreditCard(card);
            parcela.setInvoice(fatura);
            parcela.setInstallmentGroupId(grupo);
            parcela.setInstallmentNumber(grupo != null ? i + 1 : null);
            parcela.setInstallmentCount(grupo != null ? parcelas : null);

            Transaction salva = this.repository.save(parcela);

            if (primeira == null) {
                primeira = salva;
            }

            faturas.add(fatura);
        }

        faturas.forEach(invoiceService::recalculateTotal);

        return transactionMapper.toDTO(primeira);
    }

    /**
     * Divide o total em parcelas iguais. Os centavos que sobram vão para a primeira parcela
     *
     * @param   total       Valor total da compra
     * @param   parcelas    Número de parcelas
     *
     * @return  List<BigDecimal>, uma por parcela
     */
    private List<BigDecimal> dividirValor(BigDecimal total, int parcelas) {
        BigDecimal valorBase = total.divide(BigDecimal.valueOf(parcelas), 2, RoundingMode.DOWN);
        BigDecimal primeira = total.subtract(valorBase.multiply(BigDecimal.valueOf(parcelas - 1)));

        List<BigDecimal> valores = new ArrayList<>();
        valores.add(primeira);

        for (int i = 1; i < parcelas; i++) {
            valores.add(valorBase);
        }

        return valores;
    }

    /**
     * Atualiza a descrição e a categoria de todas as parcelas do grupo. Valor, data, tipo e método não mudam
     *
     * @param   parcela Parcela escolhida
     * @param   data    Dados a serem atualizados
     *
     * @return  TransactionResponseDTO
     */
    private TransactionResponseDTO atualizarParcelamento(Transaction parcela, TransactionUpdateDTO data) {
        if (data.amount() != null) {
            throw new BusinessException("Não é possível alterar o valor de uma compra parcelada");
        }

        if (data.transactionDate() != null) {
            throw new BusinessException("Não é possível mudar a data de uma parcela");
        }

        if (data.transactionType() != null && data.transactionType() != parcela.getTransactionType()) {
            throw new BusinessException("Não é possível alterar o tipo de uma compra parcelada");
        }

        if (data.paymentMethod() != null && data.paymentMethod() != parcela.getPaymentMethod()) {
            throw new BusinessException("Não é possível trocar o método de pagamento de uma compra parcelada");
        }

        List<Transaction> grupo = repository.findByInstallmentGroupId(parcela.getInstallmentGroupId());
        grupo.forEach(p -> invoiceService.assertNotPaid(p.getInvoice()));

        Category categoria = null;

        if (data.categoryId() != null && !Objects.equals(data.categoryId(), parcela.getCategory().getId())) {
            categoria = this.categoryRepository.findByIdAndUserId(data.categoryId(), this.getCurrentUserId())
                    .orElseThrow(() -> new ObjectNotFoundException("Categoria não encontrada"));

            if (categoria.getCategoryType() != parcela.getTransactionType()) {
                throw new BusinessException(
                        "O tipo de transação informado não é compativel com o tipo de categoria");
            }
        }

        for (Transaction p : grupo) {
            if (data.description() != null) p.setDescription(data.description());
            if (categoria != null) p.setCategory(categoria);
        }

        repository.saveAll(grupo);

        return transactionMapper.toDTO(parcela);
    }

    /**
     * Exclui todas as parcelas do grupo, desde que nenhuma esteja em fatura paga
     *
     * @param   parcela Parcela escolhida
     */
    private void excluirParcelamento(Transaction parcela) {
        List<Transaction> grupo = repository.findByInstallmentGroupId(parcela.getInstallmentGroupId());
        Set<Invoice> faturas = new LinkedHashSet<>();

        for (Transaction p : grupo) {
            invoiceService.assertNotPaid(p.getInvoice());
            faturas.add(p.getInvoice());
        }

        repository.deleteAll(grupo);
        faturas.forEach(invoiceService::recalculateTotal);
    }

    /**
     * Cria um lançamento com os dados da requisição, sem conta nem cartão
     *
     * @param   data        Dados informados na requisição
     * @param   category    Categoria do lançamento
     *
     * @return  Transaction
     */
    private Transaction novoLancamento(TransactionRequestDTO data, Category category) {
        Transaction transaction = new Transaction();
        transaction.setCategory(category);
        transaction.setTransactionDate(data.transactionDate());
        transaction.setTransactionType(data.transactionType());
        transaction.setDescription(data.description());
        transaction.setAmount(data.amount());
        transaction.setPaymentMethod(data.paymentMethod());
        return transaction;
    }

    /**
     * Vincula o lançamento à conta e aplica o efeito no saldo
     *
     * @param   transaction Lançamento em preparação
     * @param   data        Dados informados na requisição
     * @param   userId      Id do usuário logado
     */
    private void vincularAConta(Transaction transaction, TransactionRequestDTO data, Long userId) {
        if (data.creditCardId() != null) {
            throw new BusinessException("Somente lançamento no crédito usa cartão");
        }

        if (data.accountId() == null) {
            throw new BusinessException("A conta é obrigatória");
        }

        Account account = this.accountRepository.findByIdAndUserId(data.accountId(), userId)
                .orElseThrow(() -> new ObjectNotFoundException("Conta não encontrada"));

        if (data.transactionType() == CategoryType.EXPENSE &&
                account.hasInsufficientBalance(data.amount())) {
            throw new BusinessException("Saldo insuficiente para realizar a transação.");
        }

        BigDecimal newBalance = (data.transactionType() == CategoryType.EXPENSE) ?
                account.getBalance().subtract(data.amount()) :
                account.getBalance().add(data.amount());

        account.setBalance(newBalance);
        transaction.setAccount(account);
    }

    /**
     * Aplica no saldo da conta a diferença entre o efeito antigo e o novo da transação
     *
     * @param   transaction Transação já com os novos dados
     * @param   oldAmount   Valor antes da edição
     * @param   oldType     Tipo antes da edição
     */
    private void ajustarSaldo(Transaction transaction, BigDecimal oldAmount, CategoryType oldType) {
        BigDecimal newAmount = (transaction.getAmount() != null) ? transaction.getAmount() : BigDecimal.ZERO;
        CategoryType newType = transaction.getTransactionType();

        BigDecimal oldDelta = delta(oldType, oldAmount);
        BigDecimal newDelta = delta(newType, newAmount);

        BigDecimal differenceAmount = newDelta.subtract(oldDelta);
        BigDecimal balanceAfter = transaction.getAccount().getBalance().add(differenceAmount);

        if (balanceAfter.signum() < 0) {
            throw new BusinessException("Saldo insuficiente para atualizar a transação.");
        }
        transaction.getAccount().setBalance(balanceAfter);
    }

    /**
     * Calcula o impacto financeiro (delta) de uma transação no saldo da conta.
     *
     * @param   type      Tipo da transação (REVENUE ou EXPENSE)
     * @param   amount    Valor da transação
     *
     * @return  BigDecimal
     */
    private BigDecimal delta(CategoryType type, BigDecimal amount) {
        if (type == null) {
            return BigDecimal.ZERO;
        }

        return type == CategoryType.REVENUE ? amount : amount.negate();
    }

    /**
     * Busca uma transação pelo id, somente se pertencer a uma conta ou a um cartão do usuário logado
     *
     * @param   id  Id da transação
     *
     * @return  Transaction
     */
    private Transaction findOwnedTransaction(Long id) {
        return this.repository.findOwnedById(id, this.getCurrentUserId())
                .orElseThrow(() -> new ObjectNotFoundException("Transação não encontrada"));
    }
}
