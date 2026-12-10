package com.marcoscondejr.conde_finance_api.service;

import com.marcoscondejr.conde_finance_api.dto.transfer.TransferRequestDTO;
import com.marcoscondejr.conde_finance_api.dto.transfer.TransferResponseDTO;
import com.marcoscondejr.conde_finance_api.entity.Account;
import com.marcoscondejr.conde_finance_api.entity.Savings;
import com.marcoscondejr.conde_finance_api.entity.Transfer;
import com.marcoscondejr.conde_finance_api.exception.BusinessException;
import com.marcoscondejr.conde_finance_api.exception.ObjectNotFoundException;
import com.marcoscondejr.conde_finance_api.repository.AccountRepository;
import com.marcoscondejr.conde_finance_api.repository.SavingsRepository;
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

    @Autowired
    private SavingsRepository savingsRepository;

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
     * Cria uma transferência e move o dinheiro entre conta e caixinhas. Não conta como gasto nem receita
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

        BigDecimal amount = data.amount();

        switch (data.transferType()) {
            case ACCOUNT_TO_ACCOUNT -> {
                exigirVazio(data.fromSavingsId(), data.toSavingsId(), "Transferência entre contas não usa caixinha");

                if (data.fromAccountId() == null || data.toAccountId() == null) {
                    throw new BusinessException("Transferência entre contas precisa de conta de origem e de destino");
                }

                if (data.fromAccountId().equals(data.toAccountId())) {
                    throw new BusinessException("Conta de origem e de destino precisam ser diferentes");
                }

                Account from = findOwnedActiveAccount(data.fromAccountId());
                Account to = findOwnedActiveAccount(data.toAccountId());

                debitarBalance(from, amount);
                creditarBalance(to, amount);

                transfer.setFromAccount(from);
                transfer.setToAccount(to);
            }
            case ACCOUNT_TO_SAVINGS -> {
                exigirVazio(data.fromSavingsId(), null, "Conta para caixinha usa só a caixinha de destino");
                Savings to = findOwnedSavings(data.toSavingsId(), "A caixinha de destino é obrigatória");
                Account account = contaDaCaixinha(to, data);

                exigirAtiva(to);
                debitarBalance(account, amount);
                to.setBalance(to.getBalance().add(amount));

                transfer.setFromAccount(account);
                transfer.setToAccount(account);
                transfer.setToSavings(to);
            }
            case SAVINGS_TO_ACCOUNT -> {
                exigirVazio(null, data.toSavingsId(), "Caixinha para conta usa só a caixinha de origem");
                Savings from = findOwnedSavings(data.fromSavingsId(), "A caixinha de origem é obrigatória");
                Account account = contaDaCaixinha(from, data);

                debitarSavings(from, amount);
                creditarBalance(account, amount);

                transfer.setFromAccount(account);
                transfer.setToAccount(account);
                transfer.setFromSavings(from);
            }
            case SAVINGS_TO_SAVINGS -> {
                Savings from = findOwnedSavings(data.fromSavingsId(), "A caixinha de origem é obrigatória");
                Savings to = findOwnedSavings(data.toSavingsId(), "A caixinha de destino é obrigatória");

                if (from.getId().equals(to.getId())) {
                    throw new BusinessException("Caixinha de origem e de destino precisam ser diferentes");
                }

                if (!from.getAccount().getId().equals(to.getAccount().getId())) {
                    throw new BusinessException("As duas caixinhas precisam ser da mesma conta");
                }

                Account account = contaDaCaixinha(from, data);

                exigirAtiva(to);
                debitarSavings(from, amount);
                to.setBalance(to.getBalance().add(amount));

                transfer.setFromAccount(account);
                transfer.setToAccount(account);
                transfer.setFromSavings(from);
                transfer.setToSavings(to);
            }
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

        switch (transfer.getTransferType()) {
            case ACCOUNT_TO_SAVINGS -> {
                debitarSavings(transfer.getToSavings(), amount);
                creditarBalance(transfer.getFromAccount(), amount);
            }
            case SAVINGS_TO_ACCOUNT -> {
                debitarBalance(transfer.getFromAccount(), amount);
                transfer.getFromSavings().setBalance(transfer.getFromSavings().getBalance().add(amount));
            }
            case SAVINGS_TO_SAVINGS -> {
                debitarSavings(transfer.getToSavings(), amount);
                transfer.getFromSavings().setBalance(transfer.getFromSavings().getBalance().add(amount));
            }
            case ACCOUNT_TO_ACCOUNT -> {
                debitarBalance(transfer.getToAccount(), amount);
                creditarBalance(transfer.getFromAccount(), amount);
            }
        }

        repository.delete(transfer);
    }

    /**
     * Devolve a conta da caixinha. Se a requisição informar conta, ela precisa ser a mesma da caixinha
     */
    private Account contaDaCaixinha(Savings savings, TransferRequestDTO data) {
        Account account = savings.getAccount();

        boolean contaDiferente = (data.fromAccountId() != null && !data.fromAccountId().equals(account.getId()))
                || (data.toAccountId() != null && !data.toAccountId().equals(account.getId()));

        if (contaDiferente) {
            throw new BusinessException("A conta informada não é a conta da caixinha");
        }

        if (!account.isActive()) {
            throw new BusinessException("Conta inativa");
        }

        return account;
    }

    private void exigirVazio(Long fromSavingsId, Long toSavingsId, String message) {
        if (fromSavingsId != null || toSavingsId != null) {
            throw new BusinessException(message);
        }
    }

    private void exigirAtiva(Savings savings) {
        if (!savings.isActive()) {
            throw new BusinessException("Caixinha inativa não recebe dinheiro");
        }
    }

    private Savings findOwnedSavings(Long savingsId, String messageWhenMissing) {
        if (savingsId == null) {
            throw new BusinessException(messageWhenMissing);
        }

        return savingsRepository.findByIdAndAccountUserId(savingsId, this.getCurrentUserId())
                .orElseThrow(() -> new ObjectNotFoundException("Caixinha não encontrada"));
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

    private void debitarSavings(Savings savings, BigDecimal amount) {
        if (savings.getBalance().compareTo(amount) < 0) {
            throw new BusinessException("Saldo insuficiente na caixinha para realizar a transferência");
        }
        savings.setBalance(savings.getBalance().subtract(amount));
    }

    private TransferResponseDTO toDTO(Transfer transfer) {
        return new TransferResponseDTO(
                transfer.getId(),
                transfer.getTransferType(),
                transfer.getFromAccount().getId(),
                transfer.getToAccount().getId(),
                transfer.getFromSavings() != null ? transfer.getFromSavings().getId() : null,
                transfer.getToSavings() != null ? transfer.getToSavings().getId() : null,
                transfer.getTransferDate(),
                transfer.getAmount(),
                transfer.getReason()
        );
    }
}
