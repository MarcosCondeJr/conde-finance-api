package com.marcoscondejr.conde_finance_api.service;

import com.marcoscondejr.conde_finance_api.dto.savings.SavingsRequestDTO;
import com.marcoscondejr.conde_finance_api.dto.savings.SavingsResponseDTO;
import com.marcoscondejr.conde_finance_api.dto.savings.SavingsUpdateDTO;
import com.marcoscondejr.conde_finance_api.entity.Account;
import com.marcoscondejr.conde_finance_api.entity.Savings;
import com.marcoscondejr.conde_finance_api.exception.BusinessException;
import com.marcoscondejr.conde_finance_api.exception.ObjectNotFoundException;
import com.marcoscondejr.conde_finance_api.repository.AccountRepository;
import com.marcoscondejr.conde_finance_api.repository.SavingsRepository;
import com.marcoscondejr.conde_finance_api.repository.TransferRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class SavingsService extends BaseService {

    @Autowired
    private SavingsRepository repository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private TransferRepository transferRepository;

    /**
     * Lista as caixinhas do usuário logado, de todas as contas ou de uma conta
     *
     * @param   accountId   Id da conta, opcional
     *
     * @return  List<SavingsResponseDTO>
     */
    public List<SavingsResponseDTO> getSavings(Long accountId) {
        Long userId = this.getCurrentUserId();

        List<Savings> savings = accountId == null
                ? repository.findAllByAccountUserIdOrderByIdAsc(userId)
                : repository.findAllByAccountIdAndAccountUserIdOrderByIdAsc(accountId, userId);

        return savings.stream().map(this::toDTO).toList();
    }

    @Transactional
    public SavingsResponseDTO saveSavings(SavingsRequestDTO data) {
        Account account = accountRepository.findByIdAndUserId(data.accountId(), this.getCurrentUserId())
                .orElseThrow(() -> new ObjectNotFoundException("Conta não encontrada"));

        if (!account.isActive()) {
            throw new BusinessException("Conta inativa");
        }

        String name = data.name().trim();

        if (repository.existsByAccountIdAndName(account.getId(), name)) {
            throw new BusinessException("Já existe uma caixinha com esse nome nesta conta");
        }

        Savings savings = new Savings();
        savings.setAccount(account);
        savings.setName(name);
        savings.setBalance(BigDecimal.ZERO);
        savings.setActive(true);

        return toDTO(repository.save(savings));
    }

    @Transactional
    public SavingsResponseDTO updateSavings(Long id, SavingsUpdateDTO data) {
        Savings savings = findOwnedSavings(id);

        if (data.name() != null) {
            String name = data.name().trim();

            if (name.isEmpty()) {
                throw new BusinessException("O nome da caixinha é obrigatório");
            }

            if (repository.existsByAccountIdAndNameAndIdNot(savings.getAccount().getId(), name, id)) {
                throw new BusinessException("Já existe uma caixinha com esse nome nesta conta");
            }

            savings.setName(name);
        }

        if (data.active() != null) {
            savings.setActive(data.active());
        }

        return toDTO(repository.save(savings));
    }

    /**
     * Exclui a caixinha sem transferências e com saldo zero. Caso contrário, apenas inativa
     *
     * @param   id  Id da caixinha
     *
     * @return  Optional com a caixinha inativada, ou vazio quando foi excluída
     */
    @Transactional
    public Optional<SavingsResponseDTO> deleteSavings(Long id) {
        Savings savings = findOwnedSavings(id);

        boolean hasTransfers = transferRepository.existsByFromSavingsIdOrToSavingsId(id, id);

        if (hasTransfers || savings.getBalance().signum() != 0) {
            savings.setActive(false);
            return Optional.of(toDTO(repository.save(savings)));
        }

        repository.delete(savings);
        return Optional.empty();
    }

    private Savings findOwnedSavings(Long id) {
        return repository.findByIdAndAccountUserId(id, this.getCurrentUserId())
                .orElseThrow(() -> new ObjectNotFoundException("Caixinha não encontrada"));
    }

    private SavingsResponseDTO toDTO(Savings savings) {
        return new SavingsResponseDTO(
                savings.getId(),
                savings.getAccount().getId(),
                savings.getName(),
                savings.getBalance(),
                savings.isActive()
        );
    }
}
