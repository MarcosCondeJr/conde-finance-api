# CLAUDE.md

Contexto do projeto para o Claude Code. Mantenha este arquivo atualizado quando decisões, convenções ou o
andamento do roadmap mudarem.

## Regras de trabalho (obrigatórias)

- **Peça autorização antes de qualquer alteração.** Explique o que pretende fazer e espere o "ok" antes de criar,
  editar ou apagar arquivos, rodar comandos que mudem o estado do projeto, fazer commit, push ou deploy.
  Ler arquivos e compilar para investigar não precisa de autorização.
- **Mudanças grandes exigem spec aprovada.** Se a implementação for grande (várias classes ou camadas, nova
  funcionalidade, mudança de schema, refatoração ampla, atualização de dependências), apresente antes uma spec
  com: objetivo, o que muda (arquivos/endpoints/migrations), decisões e alternativas, riscos e como será testado.
  Só implemente depois que a spec for aprovada.
- **Comentários só quando necessário.** Nada de comentários óbvios ou extensos. O lugar principal de documentação
  é o Javadoc curto ao **criar uma função** (o que ela faz, `@param`, `@return`), no padrão já usado nos services.
  Comentários dentro do código, só para explicar um "porquê" que não é óbvio.
- **Nunca faça commit sem permissão explícita.** Ao terminar uma tarefa, deixe as alterações sem commit e
  pergunte se o dono deseja commitar. O mesmo vale para push e merge.

## O que é o projeto

**CondeFinance API**: API REST em Spring Boot para gestão financeira **pessoal** (bancos, contas, categorias
e transações de receita/despesa, com controle de saldo).

### Decisões já tomadas

- **Uso exclusivamente pessoal (single-user).** O projeto foi construído com multiusuário (cadastro público,
  roles ADMIN/USER, listagem de usuários) pensando em publicar para outras pessoas, mas o dono decidiu que será
  só para uso próprio. Prefira **fechar/remover** cadastro público e recursos de admin em vez de reforçar fluxos
  multi-tenant. Não adicione funcionalidades pensadas para vários usuários.
- **Não há nada em produção hoje.** O deploy está configurado, mas nenhum servidor roda a aplicação.
  A autenticação por JWT continua, pois o projeto pode ser publicado no futuro.
- O plano de manutenção, com o diagnóstico completo e a ordem de execução, está na seção
  [Roadmap de manutenção](#roadmap-de-manutenção) no fim deste arquivo. Consulte-o antes de propor melhorias
  e marque os itens concluídos.

## Stack

- Java 17 · Spring Boot 4.0.x (Web MVC, Data JPA, Security, Validation) · Jackson 3 (`tools.jackson.*`)
- PostgreSQL · Flyway (migrations em `src/main/resources/db/migration`)
- JWT com `com.auth0:java-jwt` · MapStruct + Lombok · springdoc-openapi (Swagger)
- Maven (use o wrapper `./mvnw`) · Docker · GitHub Actions

## Comandos

```bash
./mvnw -DskipTests compile        # compilar
./mvnw spring-boot:run            # rodar localmente (precisa do .env e de um PostgreSQL acessível)
./mvnw test                       # testes (hoje só existe contextLoads, que precisa do banco)
./mvnw -DskipTests package        # gerar o jar
```

No Windows use `mvnw.cmd` no lugar de `./mvnw` se não estiver em um shell POSIX.

## Configuração do ambiente

1. Copie `.env.example` para `.env` na raiz e preencha os valores. O `.env` **nunca** é commitado.
2. O `.env` é carregado na inicialização por `config/DotenvLoader.java` e vira propriedades de sistema,
   referenciadas em `application.properties`.
3. `JWT_SECRET` é obrigatório (mínimo 32 caracteres): sem ele a aplicação não sobe.
4. Não existe cadastro pela API. Com o banco sem usuários, a aplicação cria o usuário único a partir de
   `APP_USER_NAME`, `APP_USER_EMAIL`, `APP_USER_LOGIN` e `APP_USER_PASSWORD` (`config/UserBootstrap.java`).
   Se essas variáveis faltarem nesse caso, a aplicação não sobe.
5. O Flyway cria/atualiza o schema ao subir a aplicação. **Não** use `ddl-auto=update`.
6. Swagger: `http://localhost:8080/swagger-ui.html`, só com `SWAGGER_ENABLED=true` (padrão `false`).
7. Registros de conta, categoria e transação são sempre buscados com o id do usuário logado
   (`findByIdAndUserId` / `findByIdAndAccountUserId`); registro de outro usuário responde 404.

## Arquitetura

Camadas: `controller → service → repository → entity`, pacote base
`src/main/java/com/marcoscondejr/conde_finance_api/`:

| Pacote | Papel |
|---|---|
| `controller/` | Endpoints REST em `/api/...` (`auth/login`, `account`, `bank`, `category`, `transaction`) |
| `service/` | Regras de negócio. Services com dados do usuário estendem `BaseService` (`getCurrentUser()`/`getCurrentUserId()`) |
| `repository/` | Spring Data JPA + `JpaSpecificationExecutor` |
| `specification/` | Filtros dinâmicos das listagens (um `XxxSpecification.withFilters(...)` por entidade) |
| `dto/<entidade>/` | Records: `XxxRequestDTO` (criação), `XxxUpdateDTO` (PATCH parcial, campos nulos são ignorados), `XxxResponseDTO`, `XxxFilter` |
| `mapper/` | MapStruct, entity → ResponseDTO |
| `exception/` | Exceções de domínio + `GlobalExceptionHandler` (resposta padrão `ErrorResponse`) |
| `infra/security/` | `SecurityConfigurations`, `SecurityFilter` (lê o Bearer token), `TokenService` (JWT) |

### Regras de negócio de saldo

- `amount` é sempre positivo; o efeito no saldo vem de `transactionType` (`REVENUE` soma, `EXPENSE` subtrai).
- O `transactionType` precisa ser igual ao `categoryType` da categoria.
- O saldo da conta não pode ficar negativo (na criação, edição e exclusão de transações).
- Editar uma transação aplica no saldo só a diferença (delta antigo × delta novo).
- O saldo inicial de uma conta só pode ser alterado se ela não tiver transações.

## Convenções

- **Idioma:** código (classes, métodos, variáveis) em inglês; mensagens ao usuário, Javadoc e comentários em
  **português**.
- Listagens paginadas usam `@ParameterObject` + `@PageableDefault`, e há um endpoint `/options` sem paginação
  para combos do front-end.
- Atualizações parciais via `PATCH` com DTO de campos opcionais.
- Erros de negócio: lance a exceção de domínio adequada (`BusinessException`, `ObjectNotFoundException`, `...AlreadyExistsException`)
  e trate no `GlobalExceptionHandler`; não monte `ResponseEntity` de erro no controller.
- Mudanças de schema **sempre** por uma nova migration Flyway `V<n>__descricao.sql`. Nunca edite uma migration já aplicada.
- **Commits:** Conventional Commits em português, ex.: `feat: criando endpoint de relatório`,
  `fix: correção no cálculo do saldo`, `refactor: removendo imports desnecessários`.

## Deploy — atenção

- Todo **push na `main`** dispara `.github/workflows/deploy.yml`: build da imagem → GHCR → SSH no servidor →
  `docker run` com `--env-file /home/ubuntu/apps/condefinance-api.env`.
- Hoje não há servidor rodando, então o passo de SSH do workflow falha. Quando houver, commitar na `main` =
  publicar em produção.
- **Fluxo de branches:** todo desenvolvimento acontece na `develop` (ou em branches criadas a partir dela).
  A `main` só recebe merge da `develop` quando o dono aprovar.
  Pushes na `develop` não disparam deploy.
- Segredos de produção ficam no servidor e nos *secrets* do GitHub, nunca no repositório.

## Cuidados

- Não leia nem exiba o conteúdo de `.env` (contém credenciais); use `.env.example` como referência.
- Arquivos `hs_err_pid*.log` / `replay_pid*.log` são dumps de crash da JVM (falta de memória), não código.

## Roadmap de manutenção

Diagnóstico feito em **03/12/2026** a partir da leitura completa do código. O projeto compila sem erros.
Marque `[x]` ao concluir cada item e anote o commit, se útil.

Ordem sugerida: **Fase 1 → 2 → 3 → 4**. A Fase 5 é de decisões de produto, ainda em aberto.

### Fase 1 — Segurança ✅ concluída em 03/12/2026

- [x] **Fechar o cadastro público.** `/api/auth/register` removido; o usuário único é criado pelo `UserBootstrap`
      a partir das variáveis `APP_USER_*` quando o banco está vazio.
- [x] **Remover a parte de admin/roles.** Classes de usuário/admin removidas, `role` fora da entidade e da resposta
      do login, coluna removida pela migration V9.
- [x] **Segredo do JWT.** Sem fallback; a aplicação não sobe sem `JWT_SECRET` de no mínimo 32 caracteres.
      Ao publicar, definir `JWT_SECRET` no `condefinance-api.env` do servidor.
- [x] **Verificar o dono dos registros.** Conta, categoria e transação são buscadas pelo id + usuário logado (404 se
      não pertencer), inclusive conta/categoria usadas ao criar ou editar transações.
- [x] **Bloquear login de usuário inativo.** `isEnabled()` retorna `active`; login responde 401 "Usuário inativo" e
      tokens já emitidos deixam de autenticar.
- [x] Swagger desligado por padrão, controlado por `SWAGGER_ENABLED`.

### Fase 2 — Correções de bugs

- [ ] **Adicionar `@Transactional`** nos métodos de escrita dos services. Hoje não há nenhum: o saldo da conta só
      é persistido junto com a transação porque o open-in-view está ligado. Também há risco de condição de corrida
      no saldo, então considerar lock otimista (`@Version`) ou pessimista na conta.
- [ ] `GlobalExceptionHandler.handleUnauthorized` recebe `BusinessException`, mas trata `UnauthorizedException`
      (assinatura incompatível). Revisar também `InvalidTokenException` → 403 no handler × 401 no filtro.
- [ ] Controllers recebem `id` como `String` + `Long.parseLong`: id inválido gera erro 500. Usar `@PathVariable Long id`.
- [ ] `/{id}/{status}`: `Boolean.parseBoolean("xyz")` vira `false` sem erro. Usar `Boolean` tipado ou um body.
- [ ] `TransactionService`: tipo de transação incompatível com a categoria lança `ObjectNotFoundException` (404).
      Deveria ser `BusinessException` (400).
- [ ] `AccountService.updateStatus`: a mensagem diz "O Banco já está…" (copiar e colar).
- [ ] `AccountService.updateAccount`: ao trocar de banco, não valida se o banco está ativo.
- [ ] `AuthenticationController.login`: remover o `try/catch` que só relança a exceção.
- [ ] `TokenService.getExpirationDate`: usar `Instant.now().plus(...)` em vez de `LocalDateTime` com offset fixo `-03:00`.

### Fase 3 — Testes

- [ ] Testes unitários da lógica de saldo em `TransactionService` (criar, editar com troca de tipo e valor,
      excluir, saldo insuficiente).
- [ ] Fazer o `contextLoads` não depender de um banco externo (Testcontainers ou H2 em modo PostgreSQL).
- [ ] Tirar o `-DskipTests` do Dockerfile ou rodar os testes no workflow antes do build.

### Fase 4 — Dependências, infra e documentação

- [ ] springdoc `2.8.9` é da linha do Spring Boot 3. Atualizar para a `3.x` (Boot 4) e verificar se o Swagger abre.
- [ ] Atualizar o Spring Boot para o patch mais recente da linha 4.0 e avaliar Java 21/25 (LTS).
- [ ] Remover a versão fixa do Lombok (o Boot já gerencia).
- [ ] Trocar `java-dotenv` 5.2.2 (abandonado) + `DotenvLoader` pelo suporte nativo:
      `spring.config.import=optional:file:.env[.properties]`.
- [ ] Trocar injeção por campo (`@Autowired`) por injeção via construtor.
- [ ] Dockerfile: runtime com JRE em vez de JDK, usuário não-root, cache das dependências Maven e um `.dockerignore`.
- [ ] Migrations: `UNIQUE` em `users.login`, `(user_id, name)` em `category` e `(user_id, bank_id)` em `account`,
      além de índices nas FKs.
- [ ] README desatualizado: fala em `application.yml` e `ddl-auto: update`, mas o projeto usa `.properties`, `.env`
      e Flyway.
- [ ] Workflow: ignorar pushes que só mudam documentação (`paths-ignore`) para não redeployar à toa.

### Fase 5 — Modelagem (decidir antes de implementar)

- [ ] `PaymentMethod.CREDIT` desconta o saldo na hora. Cartão de crédito deveria virar fatura/conta a pagar?
- [ ] "Saldo nunca negativo" impede registrar cheque especial. Manter?
- [ ] `transactionType` é redundante: sempre igual ao `categoryType`. Derivar da categoria?
- [ ] Relatórios financeiros (já previstos no README).
