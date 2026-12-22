package com.marcoscondejr.conde_finance_api.event;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/**
 * Envio de e-mail dos avisos. Sem MAIL_HOST, fica desligado
 */
@Component
public class NotificationMailer {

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

    public boolean isEnabled() {
        return !this.mailHost.isBlank() && this.mailSender.getIfAvailable() != null;
    }

    public void send(String subject, String text, String... to) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(this.mailFrom.isBlank() ? this.mailUsername : this.mailFrom);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);

        this.mailSender.getObject().send(message);
    }

    /**
     * Link para uma tela do front, como "/login"
     */
    public String frontendLink(String path) {
        return this.frontendUrl.replaceAll("/+$", "") + path;
    }
}
