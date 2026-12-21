package com.marcoscondejr.conde_finance_api.service;

import com.marcoscondejr.conde_finance_api.dto.user.RegisterRequestDTO;
import com.marcoscondejr.conde_finance_api.dto.user.RegisterResponseDTO;
import com.marcoscondejr.conde_finance_api.entity.User;
import com.marcoscondejr.conde_finance_api.enums.UserStatus;
import com.marcoscondejr.conde_finance_api.event.UserRegisteredEvent;
import com.marcoscondejr.conde_finance_api.exception.UserAlreadyExistsException;
import com.marcoscondejr.conde_finance_api.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class UserService {

    @Autowired
    private UserRepository repository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    /**
     * Cadastro público: a conta nasce pendente e só entra no sistema depois de aprovada por um admin
     *
     * @param   data    Dados do cadastro
     *
     * @return  RegisterResponseDTO
     */
    @Transactional
    public RegisterResponseDTO register(RegisterRequestDTO data) {
        String email = data.email().trim();

        if (this.repository.existsByLogin(data.login()) || this.repository.existsByEmailIgnoreCase(email)) {
            throw new UserAlreadyExistsException();
        }

        User user = new User(data.name().trim(), email, data.login(), this.passwordEncoder.encode(data.password()));
        user.setStatus(UserStatus.PENDING);
        user.setAdmin(false);

        this.repository.save(user);
        this.eventPublisher.publishEvent(new UserRegisteredEvent(user.getId()));

        return new RegisterResponseDTO("Cadastro enviado. Aguarde a aprovação.");
    }
}
