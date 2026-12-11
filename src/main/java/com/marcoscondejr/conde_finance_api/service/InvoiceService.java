package com.marcoscondejr.conde_finance_api.service;

import com.marcoscondejr.conde_finance_api.dto.invoice.InvoiceDetailResponseDTO;
import com.marcoscondejr.conde_finance_api.dto.invoice.InvoiceResponseDTO;
import com.marcoscondejr.conde_finance_api.dto.transaction.TransactionResponseDTO;
import com.marcoscondejr.conde_finance_api.entity.Account;
import com.marcoscondejr.conde_finance_api.entity.CreditCard;
import com.marcoscondejr.conde_finance_api.entity.Invoice;
import com.marcoscondejr.conde_finance_api.enums.InvoiceStatus;
import com.marcoscondejr.conde_finance_api.exception.BusinessException;
import com.marcoscondejr.conde_finance_api.exception.ObjectNotFoundException;
import com.marcoscondejr.conde_finance_api.mapper.TransactionMapper;
import com.marcoscondejr.conde_finance_api.repository.AccountRepository;
import com.marcoscondejr.conde_finance_api.repository.CreditCardRepository;
import com.marcoscondejr.conde_finance_api.repository.InvoiceRepository;
import com.marcoscondejr.conde_finance_api.repository.TransactionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class InvoiceService extends BaseService {

    @Autowired
    private InvoiceRepository repository;

    @Autowired
    private CreditCardRepository creditCardRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private TransactionMapper transactionMapper;

    /**
     * Lista as faturas de um cartão do usuário logado
     *
     * @param   cardId  Id do cartão
     *
     * @return  List<InvoiceResponseDTO>
     */
    public List<InvoiceResponseDTO> getInvoicesByCard(Long cardId) {
        CreditCard card = this.creditCardRepository.findByIdAndUserId(cardId, this.getCurrentUserId())
                .orElseThrow(() -> new ObjectNotFoundException("Cartão não encontrado"));

        return repository.findAllByCreditCardIdOrderByReferenceMonthDesc(card.getId())
                .stream()
                .map(this::toDTO)
                .toList();
    }

    /**
     * Busca uma fatura com os seus lançamentos
     *
     * @param   id  Id da fatura
     *
     * @return  InvoiceDetailResponseDTO
     */
    public InvoiceDetailResponseDTO getInvoice(Long id) {
        Invoice invoice = this.findOwnedInvoice(id);

        List<TransactionResponseDTO> transactions = transactionMapper.toDTOList(
                transactionRepository.findByInvoiceIdOrderByTransactionDateAscIdAsc(id)
        );

        return new InvoiceDetailResponseDTO(toDTO(invoice), transactions);
    }

    /**
     * Paga uma fatura fechada, debitando o total da conta informada
     *
     * @param   id          Id da fatura
     * @param   accountId   Id da conta que paga a fatura
     *
     * @return  InvoiceResponseDTO
     */
    @Transactional
    public InvoiceResponseDTO pay(Long id, Long accountId) {
        Invoice invoice = this.findOwnedInvoice(id);

        InvoiceStatus status = statusOf(invoice);

        if (status == InvoiceStatus.PAID) {
            throw new BusinessException("A fatura já foi paga");
        }

        if (status == InvoiceStatus.OPEN) {
            throw new BusinessException("A fatura ainda está aberta. Só é possível pagar após o fechamento");
        }

        Account account = this.accountRepository.findByIdAndUserId(accountId, this.getCurrentUserId())
                .orElseThrow(() -> new ObjectNotFoundException("Conta não encontrada"));

        if (!account.isActive()) {
            throw new BusinessException("Conta inativa");
        }

        if (account.hasInsufficientBalance(invoice.getTotal())) {
            throw new BusinessException("Saldo insuficiente para pagar a fatura.");
        }

        account.setBalance(account.getBalance().subtract(invoice.getTotal()));

        invoice.setPaidAt(LocalDateTime.now());
        invoice.setPaidAccount(account);

        return toDTO(repository.save(invoice));
    }

    /**
     * Busca a fatura onde a compra deve entrar, criando-a se ainda não existir
     *
     * @param   card            Cartão usado na compra
     * @param   purchaseDate    Data da compra
     *
     * @return  Invoice
     */
    @Transactional
    public Invoice findOrCreate(CreditCard card, LocalDate purchaseDate) {
        LocalDate referenceMonth = referenceMonthFor(card, purchaseDate);

        return repository.findByCreditCardIdAndReferenceMonth(card.getId(), referenceMonth)
                .orElseGet(() -> repository.save(newInvoice(card, referenceMonth)));
    }

    /**
     * Garante que a fatura ainda não foi paga, pois lançamentos de fatura paga não podem mudar
     *
     * @param   invoice  Fatura a ser verificada
     */
    public void assertNotPaid(Invoice invoice) {
        if (invoice.getPaidAt() != null) {
            throw new BusinessException("A fatura já foi paga. Os lançamentos dela não podem ser alterados");
        }
    }

    /**
     * Recalcula o total da fatura somando os lançamentos dela
     *
     * @param   invoice  Fatura a ser recalculada
     */
    @Transactional
    public void recalculateTotal(Invoice invoice) {
        BigDecimal total = transactionRepository.sumAmountByInvoiceId(invoice.getId());

        invoice.setTotal(total);
        repository.save(invoice);
    }

    /**
     * Compra até o dia de fechamento, inclusive, entra na fatura do mês. Depois, na do mês seguinte
     *
     * @param   card            Cartão usado na compra
     * @param   purchaseDate    Data da compra
     *
     * @return  LocalDate, primeiro dia do mês de referência
     */
    private LocalDate referenceMonthFor(CreditCard card, LocalDate purchaseDate) {
        LocalDate firstDay = purchaseDate.withDayOfMonth(1);

        return purchaseDate.getDayOfMonth() <= card.getClosingDay() ? firstDay : firstDay.plusMonths(1);
    }

    private Invoice newInvoice(CreditCard card, LocalDate referenceMonth) {
        Invoice invoice = new Invoice();

        invoice.setCreditCard(card);
        invoice.setReferenceMonth(referenceMonth);
        invoice.setClosingDate(referenceMonth.withDayOfMonth(card.getClosingDay()));
        invoice.setDueDate(dueDateFor(card, referenceMonth));
        invoice.setTotal(BigDecimal.ZERO);

        return invoice;
    }

    /**
     * Vence no mesmo mês do fechamento se o dia de vencimento for maior que o de fechamento. Senão, no mês seguinte
     */
    private LocalDate dueDateFor(CreditCard card, LocalDate referenceMonth) {
        LocalDate month = card.getDueDay() > card.getClosingDay() ? referenceMonth : referenceMonth.plusMonths(1);

        return month.withDayOfMonth(card.getDueDay());
    }

    /**
     * Estado da fatura pela data: paga se foi paga; fechada a partir do dia seguinte ao fechamento; aberta até o fechamento
     *
     * @param   invoice  Fatura
     *
     * @return  InvoiceStatus
     */
    private InvoiceStatus statusOf(Invoice invoice) {
        if (invoice.getPaidAt() != null) {
            return InvoiceStatus.PAID;
        }

        return LocalDate.now().isAfter(invoice.getClosingDate()) ? InvoiceStatus.CLOSED : InvoiceStatus.OPEN;
    }

    private Invoice findOwnedInvoice(Long id) {
        return this.repository.findByIdAndCreditCardUserId(id, this.getCurrentUserId())
                .orElseThrow(() -> new ObjectNotFoundException("Fatura não encontrada"));
    }

    private InvoiceResponseDTO toDTO(Invoice invoice) {
        return new InvoiceResponseDTO(
                invoice.getId(),
                invoice.getCreditCard().getId(),
                YearMonth.from(invoice.getReferenceMonth()).toString(),
                invoice.getClosingDate(),
                invoice.getDueDate(),
                invoice.getTotal(),
                statusOf(invoice),
                invoice.getPaidAt()
        );
    }
}
