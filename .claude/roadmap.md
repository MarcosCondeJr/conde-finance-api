# Roadmap de manutenção (temporário)

Diagnóstico feito em **03/12/2026** a partir da leitura completa do código. Marque `[x]` ao concluir cada item.
Quando todas as fases estiverem concluídas ou descartadas, apague este arquivo e a referência a ele no `CLAUDE.md`.

Ordem: **Fase 1 → 2 → 3 → 4**. A Fase 5 é de decisões de produto, ainda em aberto.

## Fase 1 — Segurança ✅ concluída em 03/12/2026

- [x] Cadastro público removido; usuário único criado pelo `UserBootstrap` a partir de `APP_USER_*`.
- [x] Admin/roles removidos; coluna `role` removida pela migration V9.
- [x] `JWT_SECRET` obrigatório, mínimo de 32 caracteres. Ao publicar, defini-lo no `condefinance-api.env` do servidor.
- [x] Conta, categoria e transação buscadas pelo id + usuário logado (404 se não pertencer).
- [x] Usuário inativo não faz login (401) e tokens já emitidos deixam de autenticar.
- [x] Swagger desligado por padrão (`SWAGGER_ENABLED`).

## Fase 2 — Correções de bugs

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

## Fase 3 — Testes

- [ ] Testes unitários da lógica de saldo em `TransactionService` (criar, editar com troca de tipo e valor,
      excluir, saldo insuficiente).
- [ ] Fazer o `contextLoads` não depender de um banco externo (Testcontainers ou H2 em modo PostgreSQL).
- [ ] Tirar o `-DskipTests` do Dockerfile ou rodar os testes no workflow antes do build.

## Fase 4 — Dependências, infra e documentação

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
- [x] Workflow ignora pushes que só mudam documentação (`paths-ignore`), feito no commit `3201a8a`.

## Fase 5 — Modelagem (decidir antes de implementar)

- [ ] `PaymentMethod.CREDIT` desconta o saldo na hora. Cartão de crédito deveria virar fatura/conta a pagar?
- [ ] "Saldo nunca negativo" impede registrar cheque especial. Manter?
- [ ] `transactionType` é redundante: sempre igual ao `categoryType`. Derivar da categoria?
- [ ] Relatórios financeiros (já previstos no README).
