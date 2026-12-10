package com.marcoscondejr.conde_finance_api.service;

import com.marcoscondejr.conde_finance_api.dto.transfer.TransferRequestDTO;
import com.marcoscondejr.conde_finance_api.dto.transfer.TransferResponseDTO;
import com.marcoscondejr.conde_finance_api.entity.Account;
import com.marcoscondejr.conde_finance_api.entity.Transfer;
import com.marcoscondejr.conde_finance_api.enums.TransferType;
import com.marcoscondejr.conde_finance_api.exception.BusinessException;
import com.marcoscondejr.conde_finance_api.exception.ObjectNotFoundException;
import com.marcoscondejr.conde_finance_api.repository.AccountRepository;
import com.marcoscondejr.conde_finance_api.repository.TransferRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class TransferService extends BaseService {

    @Autowired
    private TransferRepository repository;

    @Autowired
    private AccountRepository accountRepository;

    /**
     * Lista as transferências do usuário logado no período
     *
     * @param   startDate   Data inicial
     * @param   endDate     Data final
     *
     * @return  List<TransferResponseDTO>
     */
    public List<TransferResponseDTO> getTransfers(LocalDate startDate, LocalDate endDate) {
        return repository.findAllByUserIdAndTransferDateBetweenOrderByTransferDateDescIdDesc(
                        this.getCurrentUserId(), startDate, endDate)
                .stream()
                .map(this::toDTO)
                .toList();
    }

    /**
     * Cria uma transferência e move o dinheiro entre os saldos. Não conta como gasto nem receita
     *
     * @param   data    Dados da transferência
     *
     * @return  TransferResponseDTO
     */
    @Transactional
    public TransferResponseDTO saveTransfer(TransferRequestDTO data) {
        Transfer transfer = new Transfer();
        transfer.setUser(this.getCurrentUser());
        transfer.setTransferType(data.transferType());
        transfer.setTransferDate(data.transferDate());
        transfer.setAmount(data.amount());
        transfer.setReason(data.reason());

        if (data.transferType() == TransferType.ACCOUNT_TO_ACCOUNT) {
            if (data.fromAccountId() == null || data.toAccountId() == null) {
                throw new BusinessException("Transferência entre contas precisa de conta de origem e de destino");
            }

            if (data.fromAccountId().equals(data.toAccountId())) {
                throw new BusinessException("Conta de origem e de destino precisam ser diferentes");
            }

            Account from = this.findOwnedActiveAccount(data.fromAccountId());
            Account to = this.findOwnedActiveAccount(data.toAccountId());

            debitarBalance(from, data.amount());
            creditarBalance(to, data.amount());

            transfer.setFromAccount(from);
            transfer.setToAccount(to);
        } else {
            if (data.fromAccountId() == null || data.toAccountId() != null) {
                throw new BusinessException("Transferência para caixinha precisa só da conta, sem destino");
            }

            Account account = this.findOwnedActiveAccount(data.fromAccountId());

            if (data.transferType() == TransferType.ACCOUNT_TO_SAVINGS) {
                debitarBalance(account, data.amount());
                account.setSavingsBalance(account.getSavingsBalance().add(data.amount()));
            } else {
                debitarSavings(account, data.amount());
                creditarBalance(account, data.amount());
            }

            transfer.setFromAccount(account);
            transfer.setToAccount(account);
        }

        return toDTO(repository.save(transfer));
    }

    /**
     * Exclui uma transferência e desfaz o efeito nos saldos
     *
     * @param   id  Id da transferência
     */
    @Transactional
    public void deleteTransfer(Long id) {
        Transfer transfer = repository.findByIdAndUserId(id, this.getCurrentUserId())
                .orElseThrow(() -> new ObjectNotFoundException("Transferência não encontrada"));

        BigDecimal amount = transfer.getAmount();
        Account from = transfer.getFromAccount();
        Account to = transfer.getToAccount();

        switch (transfer.getTransferType()) {
            case ACCOUNT_TO_SAVINGS -> {
                debitarSavings(from, amount);
                creditarBalance(from, amount);
            }
            case SAVINGS_TO_ACCOUNT -> {
                debitarBalance(from, amount);
                from.setSavingsBalance(from.getSavingsBalance().add(amount));
            }
            case ACCOUNT_TO_ACCOUNT -> {
                debitarBalance(to, amount);
                creditarBalance(from, amount);
            }
        }

        repository.delete(transfer);
    }

    private Account findOwnedActiveAccount(Long accountId) {
        Account account = accountRepository.findByIdAndUserId(accountId, this.getCurrentUserId())
                .orElseThrow(() -> new ObjectNotFoundException("Conta não encontrada"));

        if (!account.isActive()) {
            throw new BusinessException("Conta inativa");
        }

        return account;
    }

    private void debitarBalance(Account account, BigDecimal amount) {
        if (account.hasInsufficientBalance(amount)) {
            throw new BusinessException("Saldo insuficiente na conta para realizar a transferência");
        }
        account.setBalance(account.getBalance().subtract(amount));
    }

    private void creditarBalance(Account account, BigDecimal amount) {
        account.setBalance(account.getBalance().add(amount));
    }

    private void debitarSavings(Account account, BigDecimal amount) {
        if (account.getSavingsBalance().compareTo(amount) < 0) {
            throw new BusinessException("Saldo insuficiente na caixinha para realizar a transferência");
        }
        account.setSavingsBalance(account.getSavingsBalance().subtract(amount));
    }

    private TransferResponseDTO toDTO(Transfer transfer) {
        return new TransferResponseDTO(
                transfer.getId(),
                transfer.getTransferType(),
                transfer.getFromAccount().getId(),
                transfer.getToAccount().getId(),
                transfer.getTransferDate(),
                transfer.getAmount(),
                transfer.getReason()
        );
    }
}
