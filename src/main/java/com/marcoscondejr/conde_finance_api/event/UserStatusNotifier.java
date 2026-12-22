package com.marcoscondejr.conde_finance_api.event;

import com.marcoscondejr.conde_finance_api.entity.User;
import com.marcoscondejr.conde_finance_api.enums.UserStatus;
import com.marcoscondejr.conde_finance_api.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Avisa o usuário por e-mail quando o admin aprova, recusa, bloqueia ou reativa o cadastro.
 * Roda depois do commit e em segundo plano: falha no envio só vai para o log
 */
@Component
public class UserStatusNotifier {

    private static final Logger log = LoggerFactory.getLogger(UserStatusNotifier.class);

    @Autowired
    private UserRepository repository;

    @Autowired
    private NotificationMailer mailer;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onStatusChanged(UserStatusChangedEvent event) {
        if (!this.mailer.isEnabled()) {
            log.info("E-mail não configurado (MAIL_HOST): aviso de status do usuário não enviado.");
            return;
        }

        try {
            User user = this.repository.findById(event.userId()).orElse(null);
            if (user == null) {
                return;
            }

            Message message = this.buildMessage(user, event.from(), event.to());
            this.mailer.send(message.subject(), message.text(), user.getEmail());
        } catch (Exception ex) {
            log.error("Falha ao enviar o aviso de status (usuário {}).", event.userId(), ex);
        }
    }

    private Message buildMessage(User user, UserStatus from, UserStatus to) {
        String greeting = "Olá, %s.\n\n".formatted(user.getName());
        String login = this.mailer.frontendLink("/login");

        return switch (to) {
            case ACTIVE -> from == UserStatus.BLOCKED
                    ? new Message("Conde Finance: acesso reativado", greeting
                            + "Seu acesso ao Conde Finance foi reativado. Você já pode entrar em: " + login + "\n")
                    : new Message("Conde Finance: cadastro aprovado", greeting
                            + "Seu cadastro no Conde Finance foi aprovado. Você já pode entrar com o seu login e senha em: "
                            + login + "\n");
            case REJECTED -> new Message("Conde Finance: cadastro não aprovado", greeting
                    + "Seu cadastro no Conde Finance não foi aprovado. Se achar que foi um engano, fale com o administrador.\n");
            case BLOCKED -> new Message("Conde Finance: acesso bloqueado", greeting
                    + "Seu acesso ao Conde Finance foi bloqueado. Se tiver dúvidas, fale com o administrador.\n");
            case PENDING -> throw new IllegalStateException("Nenhuma ação do admin volta o cadastro para pendente.");
        };
    }

    private record Message(String subject, String text) {
    }
}
