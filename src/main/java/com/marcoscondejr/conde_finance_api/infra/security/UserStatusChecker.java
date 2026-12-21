package com.marcoscondejr.conde_finance_api.infra.security;

import com.marcoscondejr.conde_finance_api.entity.User;
import com.marcoscondejr.conde_finance_api.exception.UserNotActiveException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsChecker;

/**
 * Barra o login de quem não está ativo. Roda depois da senha conferida,
 * para não revelar o status de um login a quem não sabe a senha
 */
public class UserStatusChecker implements UserDetailsChecker {

    @Override
    public void check(UserDetails details) {
        if (!(details instanceof User user)) {
            return;
        }

        switch (user.getStatus()) {
            case ACTIVE -> { }
            case PENDING -> throw new UserNotActiveException("Cadastro aguardando aprovação.");
            case REJECTED -> throw new UserNotActiveException("Cadastro não aprovado.");
            case BLOCKED -> throw new UserNotActiveException("Usuário bloqueado.");
        }
    }
}
