package com.marcoscondejr.conde_finance_api.service;

import com.marcoscondejr.conde_finance_api.dto.account.AccountResponseDTO;
import com.marcoscondejr.conde_finance_api.dto.creditcard.CreditCardRequestDTO;
import com.marcoscondejr.conde_finance_api.dto.creditcard.CreditCardResponseDTO;
import com.marcoscondejr.conde_finance_api.dto.creditcard.CreditCardUpdateDTO;
import com.marcoscondejr.conde_finance_api.entity.Account;
import com.marcoscondejr.conde_finance_api.entity.CreditCard;
import com.marcoscondejr.conde_finance_api.exception.BusinessException;
import com.marcoscondejr.conde_finance_api.exception.ObjectNotFoundException;
import com.marcoscondejr.conde_finance_api.mapper.AccountMapper;
import com.marcoscondejr.conde_finance_api.repository.AccountRepository;
import com.marcoscondejr.conde_finance_api.repository.CreditCardRepository;
import com.marcoscondejr.conde_finance_api.repository.InvoiceRepository;
import com.marcoscondejr.conde_finance_api.repository.TransactionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class CreditCardService extends BaseService {

    @Autowired
    private CreditCardRepository repository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private InvoiceRepository invoiceRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private AccountMapper accountMapper;

    /**
     * Lista os cartões do usuário logado
     *
     * @return  List<CreditCardResponseDTO>
     */
    public List<CreditCardResponseDTO> getCreditCards() {
        return repository.findAllByUserIdOrderByIdAsc(this.getCurrentUserId())
                .stream()
                .map(this::toDTO)
                .toList();
    }

    /**
     * Cadastra um novo cartão vinculado a uma conta do usuário
     *
     * @param   data    Dados do cartão
     *
     * @return  CreditCardResponseDTO
     */
    @Transactional
    public CreditCardResponseDTO saveCreditCard(CreditCardRequestDTO data) {
        CreditCard card = new CreditCard();

        card.setUser(this.getCurrentUser());
        card.setDescription(data.description());
        card.setAccount(this.findOwnedActiveAccount(data.accountId()));
        card.setClosingDay(data.closingDay());
        card.setDueDay(data.dueDay());
        card.setActive(true);

        return toDTO(repository.save(card));
    }

    /**
     * Atualiza um cartão. Os dias só mudam sem fatura não paga, para as datas já calculadas continuarem corretas
     *
     * @param   id      Id do cartão
     * @param   data    Dados a serem atualizados
     *
     * @return  CreditCardResponseDTO
     */
    @Transactional
    public CreditCardResponseDTO updateCreditCard(Long id, CreditCardUpdateDTO data) {
        CreditCard card = this.findOwnedCard(id);

        if (data.description() != null) {
            card.setDescription(data.description());
        }

        if (data.accountId() != null) {
            card.setAccount(this.findOwnedActiveAccount(data.accountId()));
        }

        boolean changesDays = (data.closingDay() != null && data.closingDay() != card.getClosingDay())
                || (data.dueDay() != null && data.dueDay() != card.getDueDay());

        if (changesDays) {
            if (invoiceRepository.existsByCreditCardIdAndPaidAtIsNull(id)) {
                throw new BusinessException(
                        "Há faturas não pagas neste cartão. Os dias só podem mudar depois de pagá-las");
            }

            if (data.closingDay() != null) card.setClosingDay(data.closingDay());
            if (data.dueDay() != null) card.setDueDay(data.dueDay());
        }

        if (data.active() != null) {
            card.setActive(data.active());
        }

        return toDTO(repository.save(card));
    }

    /**
     * Exclui um cartão sem lançamentos. Se ele já tiver lançamentos ou faturas, apenas é inativado
     *
     * @param   id  Id do cartão
     *
     * @return  Optional com o cartão inativado, ou vazio quando foi excluído
     */
    @Transactional
    public Optional<CreditCardResponseDTO> deleteCreditCard(Long id) {
        CreditCard card = this.findOwnedCard(id);

        if (transactionRepository.existsByCreditCardId(id) || invoiceRepository.existsByCreditCardId(id)) {
            card.setActive(false);
            return Optional.of(toDTO(repository.save(card)));
        }

        repository.delete(card);
        return Optional.empty();
    }

    private CreditCard findOwnedCard(Long id) {
        return this.repository.findByIdAndUserId(id, this.getCurrentUserId())
                .orElseThrow(() -> new ObjectNotFoundException("Cartão não encontrado"));
    }

    private Account findOwnedActiveAccount(Long accountId) {
        Account account = this.accountRepository.findByIdAndUserId(accountId, this.getCurrentUserId())
                .orElseThrow(() -> new ObjectNotFoundException("Conta não encontrada"));

        if (!account.isActive()) {
            throw new BusinessException("Conta inativa");
        }

        return account;
    }

    private CreditCardResponseDTO toDTO(CreditCard card) {
        AccountResponseDTO account = accountMapper.toDTO(card.getAccount());

        return new CreditCardResponseDTO(
                card.getId(),
                card.getDescription(),
                account,
                card.getClosingDay(),
                card.getDueDay(),
                card.isActive()
        );
    }
}
