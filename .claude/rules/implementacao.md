---
paths:
  - "src/**"
  - "pom.xml"
---

# Regras de implementação

## Arquitetura

Camadas `controller → service → repository → entity`, pacote base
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
| `config/` | `DotenvLoader`, `UserBootstrap`, Swagger e Spring Data |

## Código

- **Idioma:** código (classes, métodos, variáveis) em inglês; mensagens ao usuário, Javadoc e comentários em português.
- **Comentários só quando necessário.** Nada de comentários óbvios ou extensos. O principal é o Javadoc curto ao
  **criar uma função** (o que ela faz, `@param`, `@return`), no padrão já usado nos services. Dentro do código,
  só para explicar um "porquê" que não é óbvio.
- Listagens paginadas usam `@ParameterObject` + `@PageableDefault`; há também um endpoint `/options` sem paginação
  para combos do front-end.
- Atualizações parciais via `PATCH` com DTO de campos opcionais.
- Erros de negócio: lance a exceção de domínio adequada (`BusinessException`, `ObjectNotFoundException`,
  `...AlreadyExistsException`) e trate no `GlobalExceptionHandler`; não monte `ResponseEntity` de erro no controller.
- **Dono dos registros:** conta, categoria e transação são sempre buscadas pelo id **junto com o usuário logado**
  (`findByIdAndUserId` / `findByIdAndAccountUserId`), nunca só por `findById`. Registro de outro usuário responde 404.
  Bancos são compartilhados.

## Banco de dados

- Mudanças de schema **sempre** por uma nova migration Flyway `V<n>__descricao.sql`. Nunca edite uma migration
  já aplicada. Não use `ddl-auto=update`.

## Regras de negócio de saldo

- `amount` é sempre positivo; o efeito no saldo vem de `transactionType` (`REVENUE` soma, `EXPENSE` subtrai).
- O `transactionType` precisa ser igual ao `categoryType` da categoria.
- O saldo da conta não pode ficar negativo (na criação, edição e exclusão de transações).
- Editar uma transação aplica no saldo só a diferença (delta antigo × delta novo).
- O saldo inicial de uma conta só pode ser alterado se ela não tiver transações.
