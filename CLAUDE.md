# CondeFinance API

API REST em Spring Boot para gestão financeira **pessoal**: bancos, contas, categorias e transações de
receita/despesa, com controle de saldo.

Regras de trabalho e de implementação ficam em `.claude/rules/`. O plano de manutenção em andamento está em
`.claude/roadmap.md`: leia antes de propor melhorias e marque os itens concluídos.

## Decisões do projeto

- **Uso exclusivamente pessoal (single-user).** O projeto nasceu multiusuário, mas será só para uso próprio.
  Não adicione funcionalidades pensadas para vários usuários.
- **Não há nada em produção.** O deploy está configurado, mas nenhum servidor roda a aplicação.
  A autenticação por JWT continua, pois o projeto pode ser publicado no futuro.

## Stack

- Java 17 · Spring Boot 4.0.x (Web MVC, Data JPA, Security, Validation) · Jackson 3 (`tools.jackson.*`)
- PostgreSQL · Flyway (migrations em `src/main/resources/db/migration`)
- JWT com `com.auth0:java-jwt` · MapStruct + Lombok · springdoc-openapi (Swagger)
- Maven (wrapper `./mvnw`) · Docker · GitHub Actions

## Comandos

```bash
./mvnw -DskipTests compile        # compilar
./mvnw spring-boot:run            # rodar localmente (precisa do .env e de um PostgreSQL acessível)
./mvnw test                       # testes (hoje só existe contextLoads, que precisa do banco)
./mvnw -DskipTests package        # gerar o jar
```

No Windows, fora de um shell POSIX, use `mvnw.cmd`.

## Configuração do ambiente

- Copie `.env.example` para `.env` e preencha. O `.env` é carregado por `config/DotenvLoader.java` e nunca é commitado.
- `JWT_SECRET` é obrigatório (mínimo 32 caracteres): sem ele a aplicação não sobe.
- Não existe cadastro pela API. Com o banco sem usuários, `config/UserBootstrap.java` cria o usuário único a partir
  de `APP_USER_NAME`, `APP_USER_EMAIL`, `APP_USER_LOGIN` e `APP_USER_PASSWORD`; sem elas, a aplicação não sobe.
- O Flyway cria/atualiza o schema ao subir a aplicação.
- Swagger em `http://localhost:8080/swagger-ui.html`, só com `SWAGGER_ENABLED=true` (padrão `false`).
