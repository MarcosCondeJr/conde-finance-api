package com.marcoscondejr.conde_finance_api.event;

import com.marcoscondejr.conde_finance_api.entity.User;
import com.marcoscondejr.conde_finance_api.enums.UserStatus;
import com.marcoscondejr.conde_finance_api.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.format.DateTimeFormatter;

/**
 * Avisa os admins por e-mail sobre cadastro novo. Roda depois do commit e em segundo plano:
 * falha no envio só vai para o log e não desfaz o cadastro
 */
@Component
public class NewUserNotifier {

    private static final Logger log = LoggerFactory.getLogger(NewUserNotifier.class);
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @Autowired
    private UserRepository repository;

    @Autowired
    private ObjectProvider<JavaMailSender> mailSender;

    @Value("${spring.mail.host:}")
    private String mailHost;

    @Value("${spring.mail.username:}")
    private String mailUsername;

    @Value("${app.mail.from:}")
    private String mailFrom;

    @Value("${app.frontend.url:}")
    private String frontendUrl;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onUserRegistered(UserRegisteredEvent event) {
        JavaMailSender sender = this.mailSender.getIfAvailable();

        if (this.mailHost.isBlank() || sender == null) {
            log.info("E-mail não configurado (MAIL_HOST): aviso de cadastro novo não enviado.");
            return;
        }

        try {
            User user = this.repository.findById(event.userId()).orElse(null);
            if (user == null) {
                return;
            }

            String[] recipients = this.repository.findAllByAdminTrueAndStatus(UserStatus.ACTIVE).stream()
                    .map(User::getEmail)
                    .toArray(String[]::new);

            if (recipients.length == 0) {
                log.warn("Nenhum admin ativo para receber o aviso de cadastro novo.");
                return;
            }

            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(this.mailFrom.isBlank() ? this.mailUsername : this.mailFrom);
            message.setTo(recipients);
            message.setSubject("Conde Finance: novo cadastro aguardando aprovação");
            message.setText(this.buildText(user));

            sender.send(message);
        } catch (Exception ex) {
            log.error("Falha ao enviar o aviso de cadastro novo (usuário {}).", event.userId(), ex);
        }
    }

    private String buildText(User user) {
        return """
                Um novo cadastro está aguardando a sua aprovação.

                Nome: %s
                E-mail: %s
                Data: %s

                Para aprovar ou recusar, acesse: %s/users
                """.formatted(
                user.getName(),
                user.getEmail(),
                user.getCreatedAt().format(DATE_FORMAT),
                this.frontendUrl.replaceAll("/+$", "")
        );
    }
}
