# Spec — Remover `transactionType` (etapa 3 da Fase 5)

Status: **aprovada e implementada** (08/12/2026), sem commit. Decisão de origem: `docs/decisions/0003-transactiontype-derivado-da-categoria.md` (opção B).

## Situação atual

- Coluna `transactions.transaction_type` existe desde a V5. Sempre igual a `category.category_type`.
- Dados de dev: 2 lançamentos, nenhum divergente da categoria (checado em 08/12/2026).
- A constraint `ck_transactions_origin` (V12) usa `transaction_type = 'EXPENSE'`, então precisa ser recriada antes de remover a coluna.

## Regras

- O tipo do lançamento é sempre o da categoria. Não existe mais campo separado.
- Crédito continua sendo sempre despesa. Essa regra fica no service, porque o banco não consegue checar a categoria.
- Trocar a categoria muda o tipo. Quando o tipo muda, o saldo da conta é ajustado pela diferença, como já acontece hoje.

## Migration

`V14__drop_transaction_type.sql`, em um único arquivo:
1. Bloco `DO` que aborta a migration se houver lançamento com tipo diferente da categoria.
2. Remove `ck_transactions_origin`.
3. Recria `ck_transactions_origin` sem a cláusula `transaction_type`.
4. Remove a coluna `transaction_type`.

## Contrato

- Request: sai `transactionType`. Campo enviado por cliente antigo é ignorado pelo Spring (conferir no teste).
- Response: sai `transactionType`. O tipo passa a vir em `category.categoryType`.
- Update: sai `transactionType`. Trocar `categoryId` é o único jeito de mudar o tipo.
- Filtro `GET /api/transaction`: o parâmetro `transactionType` continua existindo, mas filtra por `category.categoryType`. O front não precisa mudar a query.

## Código afetado

- `Transaction` (entity), `TransactionRequestDTO`, `TransactionUpdateDTO`, `TransactionResponseDTO`.
- `TransactionService`: validações de tipo passam a usar a categoria. Em `updateTransaction`, o tipo antigo deve ser capturado da categoria **antes** de trocá-la.
- `TransactionSpecification`: filtro por join com `category`.

## Verificação

- `./mvnw -DskipTests package`.
- Migration aplicada no `conde_finance_teste` (que já tem V1 a V13).
- Roteiro de API: criar à vista e no crédito, trocar categoria mudando o tipo (saldo ajustado), filtrar por tipo, request com `transactionType` antigo ignorado.
- Testes automatizados ficam para a Fase 3.

## Fora desta etapa

- Front: deve parar de enviar `transactionType` e ler `category.categoryType`. Vai junto na mesma entrega.
