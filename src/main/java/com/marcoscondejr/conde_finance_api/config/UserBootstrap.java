package com.marcoscondejr.conde_finance_api.config;

import com.marcoscondejr.conde_finance_api.entity.User;
import com.marcoscondejr.conde_finance_api.enums.UserStatus;
import com.marcoscondejr.conde_finance_api.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class UserBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(UserBootstrap.class);

    @Autowired
    private UserRepository repository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${app.user.name}")
    private String name;

    @Value("${app.user.email}")
    private String email;

    @Value("${app.user.login}")
    private String login;

    @Value("${app.user.password}")
    private String password;

    /**
     * Cria o usuário inicial (ativo e admin) a partir das variáveis APP_USER_*,
     * somente quando ainda não existe nenhum usuário no banco
     *
     * @param   args    Argumentos de inicialização da aplicação
     */
    @Override
    public void run(ApplicationArguments args) {
        if (repository.count() > 0) {
            return;
        }

        if (isBlank(name) || isBlank(email) || isBlank(login) || isBlank(password)) {
            throw new IllegalStateException(
                    "Nenhum usuário cadastrado. Defina APP_USER_NAME, APP_USER_EMAIL, "
                            + "APP_USER_LOGIN e APP_USER_PASSWORD para criar o usuário inicial.");
        }

        User user = new User(name, email, login, passwordEncoder.encode(password));
        user.setStatus(UserStatus.ACTIVE);
        user.setAdmin(true);

        repository.save(user);
        log.info("Usuário inicial '{}' criado.", login);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
