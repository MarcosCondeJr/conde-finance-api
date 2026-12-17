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

## Fase 2 — Correções de bugs ✅ concluída em 04/12/2026

- [x] `@Transactional` nos services (`readOnly` na classe, escrita nos métodos) e `spring.jpa.open-in-view=false`.
- [x] Ids e status da URL tipados (`Long`/`Boolean`); valor inválido responde 400.
- [x] Tipo de transação incompatível e banco inativo respondem 400; `UnauthorizedException` removida;
      `TokenCreationException` responde 500.
- [x] Sem token ou com token de usuário inativo responde 401 em JSON (antes 403 sem corpo).
- [x] Handler genérico: erros inesperados respondem 500 em `ErrorResponse`; erros do Spring mantêm o status.
- [x] Mensagens corrigidas, banco ativo validado ao trocar o banco da conta, `try/catch` inútil removido do login,
      expiração do token com `Instant`.
- Pendente se o projeto for publicado: proteger o saldo contra operações simultâneas com lock otimista
  (`@Version` na conta). Decisão D2 da Fase 2 optou só pelo `@Transactional` por ser uso pessoal.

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

- [ ] `PaymentMethod.CREDIT` desconta o saldo na hora. Cartão de crédito com fatura: **implementado**, sem commit
      (branch `feature/cartao-credito-fatura`; spec em `docs/specs/cartao-credito-fatura.md`). Falta o front
      enviar `creditCardId` no crédito.
- [ ] "Saldo nunca negativo" impede registrar cheque especial. **Em observação**
      (`docs/decisions/0002-cheque-especial-em-observacao.md`).
- [ ] `transactionType` é redundante. **Decidido** remover a coluna e o campo do contrato, na etapa 3, depois da
      etapa 1 (`docs/decisions/0003-transactiontype-derivado-da-categoria.md`).
- [ ] Relatórios financeiros (já previstos no README).
