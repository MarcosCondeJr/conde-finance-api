package com.marcoscondejr.conde_finance_api.service;

import com.marcoscondejr.conde_finance_api.entity.Transaction;
import com.marcoscondejr.conde_finance_api.exception.BusinessException;
import com.marcoscondejr.conde_finance_api.repository.TransactionRepository;
import com.marcoscondejr.conde_finance_api.specification.AccountSpecification;
import com.marcoscondejr.conde_finance_api.dto.account.AccountFilter;
import com.marcoscondejr.conde_finance_api.dto.account.AccountRequestDTO;
import com.marcoscondejr.conde_finance_api.dto.account.AccountResponseDTO;
import com.marcoscondejr.conde_finance_api.dto.account.AccountUpdateDTO;
import com.marcoscondejr.conde_finance_api.entity.Account;
import com.marcoscondejr.conde_finance_api.entity.Bank;
import com.marcoscondejr.conde_finance_api.entity.User;
import com.marcoscondejr.conde_finance_api.exception.AccountAlreadyExistsException;
import com.marcoscondejr.conde_finance_api.exception.ObjectNotFoundException;
import com.marcoscondejr.conde_finance_api.mapper.AccountMapper;
import com.marcoscondejr.conde_finance_api.repository.AccountRepository;
import com.marcoscondejr.conde_finance_api.repository.BankRepository;
import com.marcoscondejr.conde_finance_api.repository.CreditCardRepository;
import com.marcoscondejr.conde_finance_api.repository.RecurringExpenseRepository;
import com.marcoscondejr.conde_finance_api.repository.SavingsRepository;
import com.marcoscondejr.conde_finance_api.repository.TransferRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class AccountService extends BaseService {

    @Autowired
    private AccountRepository repository;

    @Autowired
    private BankRepository bankRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private CreditCardRepository creditCardRepository;

    @Autowired
    private TransferRepository transferRepository;

    @Autowired
    private SavingsRepository savingsRepository;

    @Autowired
    private RecurringExpenseRepository recurringExpenseRepository;

    @Autowired
    private AccountMapper accountMapper;

    /**
     * Lista as contas de um determinado usuário
     *
     * @return  List<AccountResponseDTO>
     */
    public Page<AccountResponseDTO> getAccounts(AccountFilter filter, Pageable pageable) {
        Long userId = this.getCurrentUserId();

        Specification<Account> spec = AccountSpecification.withFilters(userId, filter);

        Page<Account> accounts = repository.findAll(spec, pageable);
        return accounts.map(accountMapper::toDTO);
    }

    /**
     * Busca uma determinada conta por Id
     *
     * @param   id  Id da conta
     *
     * @return  AccountResponseDTO
     */
    public AccountResponseDTO getAccountById(Long id) {
        return accountMapper.toDTO(this.findOwnedAccount(id));
    }

    /**
     * Salva uma nova conta
     *
     * @param   data    Dados da nova conta
     *
     * @return  AccountResponseDTO
     */
    @Transactional
    public AccountResponseDTO saveAccount(AccountRequestDTO data) {
        User user = this.getCurrentUser();

        if (this.repository.existsByBankIdAndUserId(data.bankId(), user.getId())) {
            throw new AccountAlreadyExistsException("Já existe uma conta cadastrada com esse banco");
        }

        Bank bank = this.findActiveBank(data.bankId());

        Account account = new Account();
        account.setDescription(data.description());
        account.setBank(bank);
        account.setInitialBalance(data.initialBalance());
        account.setBalance(data.initialBalance());
        account.setUser(user);

        Account accountSave = this.repository.save(account);

        return accountMapper.toDTO(accountSave);
    }

    /**
     * Atualiza uma determinada conta
     *
     * @param   id      Id da conta a ser editada
     * @param   data    Dados a serem atualizados
     *
     * @return  AccountResponseDTO
     */
    @Transactional
    public AccountResponseDTO updateAccount(Long id, AccountUpdateDTO data) {
        Account account = this.findOwnedAccount(id);

        Long userId = this.getCurrentUserId();

        if (data.bankId() != null) {
            if (this.repository.existsByBankIdAndUserIdAndIdNot(data.bankId(), userId, id)) {
                throw new AccountAlreadyExistsException("Já existe uma conta cadastrada com esse banco");
            }

            account.setBank(this.findActiveBank(data.bankId()));
        }

        if (data.description() != null) {
            account.setDescription(data.description());
        }

        if (data.initialBalance() != null) {
            List<Transaction> transactions = transactionRepository.findByAccountId(id);

            if (!transactions.isEmpty()) {
                throw new BusinessException("Não é possivel alterar o valor inicial da conta, pois existe transações.");
            }

            account.setInitialBalance(data.initialBalance());
            account.setBalance(data.initialBalance());
        }

        this.repository.save(account);

        return accountMapper.toDTO(account);
    }

    /**
     * Exclui uma conta por id
     *
     * @param   id  id da conta a ser excluida
     */
    @Transactional
    public void deleteAccount(Long id) {
        Account account = this.findOwnedAccount(id);

        if (creditCardRepository.existsByAccountId(id)) {
            throw new BusinessException("Não é possível excluir a conta, pois existe cartão vinculado a ela");
        }

        if (savingsRepository.existsByAccountId(id)) {
            throw new BusinessException("Não é possível excluir a conta, pois existe caixinha nela");
        }

        if (transferRepository.existsByFromAccountIdOrToAccountId(id, id)) {
            throw new BusinessException("Não é possível excluir a conta, pois existem transferências nela");
        }

        if (recurringExpenseRepository.existsByAccountId(id)) {
            throw new BusinessException("Não é possível excluir a conta, pois existe despesa recorrente nela");
        }

        this.repository.delete(account);
    }

    /**
     * Retorna as options de account, para usar nos formulário
     *
     * @return  List<AccountResponseDTO>
     */
    public List<AccountResponseDTO> getAccountOptions() {
        Long userId = this.getCurrentUserId();

        return accountMapper.toDTOList(repository.findAllByActiveAndUserId(true, userId));
    }

    /**
     * Atualiza o status de uma conta, ativando ou inativando
     *
     * @param   id      Id da conta
     * @param   active  tipo de status, true -> ativa, false -> inativa
     */
    @Transactional
    public AccountResponseDTO updateStatus(Long id, Boolean active) {
        Account account = this.findOwnedAccount(id);

        if (account.isActive() == active) {
            throw new BusinessException(
                    "A conta já está " + (active ? "ativa" : "inativa")
            );
        }

        account.setActive(active);
        repository.save(account);

        return accountMapper.toDTO(account);
    }

    /**
     * Busca uma conta pelo id, somente se pertencer ao usuário logado
     *
     * @param   id  Id da conta
     *
     * @return  Account
     */
    private Account findOwnedAccount(Long id) {
        return this.repository.findByIdAndUserId(id, this.getCurrentUserId())
                .orElseThrow(() -> new ObjectNotFoundException("Conta não encontrada"));
    }

    /**
     * Busca um banco pelo id, exigindo que esteja ativo
     *
     * @param   bankId  Id do banco
     *
     * @return  Bank
     */
    private Bank findActiveBank(Long bankId) {
        Bank bank = this.bankRepository.findById(bankId)
                .orElseThrow(() -> new ObjectNotFoundException("Banco não encontrado"));

        if (!bank.getActive()) {
            throw new BusinessException("Banco inativo");
        }

        return bank;
    }
}
