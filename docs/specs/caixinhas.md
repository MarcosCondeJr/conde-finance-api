# Spec — Caixinhas com nome

Status: **aprovada** (10/12/2026). Implementação na branch `feature/caixinhas`, sem commit.
Complementa `docs/specs/recorrencias-e-transferencias.md` e `docs/decisions/0004-saldo-caixinhas-e-sobras.md`.

## Decisões

- Uma conta pode ter várias caixinhas, cada uma com nome e saldo próprio.
- Mover dinheiro entre caixinhas da mesma conta entra agora.
- Meta (valor-alvo e data) fica para a fase 4.
- Sem caixinha "Geral" de migração: o ambiente de dev será limpo antes de receber os dados reais.

## Modelo

- **Caixinha (`savings`):** conta, nome (único na conta), saldo (nunca negativo), ativa.
- **Saldo de caixinhas da conta:** soma das caixinhas dela. A resposta da conta mantém `savingsBalance` como esse total.
- **Transferência:** ganha `fromSavingsId` e `toSavingsId`.

## Tipos de transferência

| Tipo | Origem | Destino |
|---|---|---|
| `ACCOUNT_TO_SAVINGS` | saldo da conta | `toSavingsId` |
| `SAVINGS_TO_ACCOUNT` | `fromSavingsId` | saldo da conta da caixinha |
| `SAVINGS_TO_SAVINGS` | `fromSavingsId` | `toSavingsId`, mesma conta, caixinhas diferentes |
| `ACCOUNT_TO_ACCOUNT` | `fromAccountId` | `toAccountId` |

- Nos tipos com caixinha, a conta vem da caixinha. Se `fromAccountId` ou `toAccountId` vier preenchido, precisa ser a conta da caixinha.
- Nenhum tipo conta como gasto ou receita.

## Regras

- Caixinha só é criada em conta ativa do usuário.
- Caixinha inativa não recebe dinheiro, mas ainda pode entregar (para o dinheiro não ficar preso).
- Excluir caixinha: só sem transferências e com saldo zero. Caso contrário, é inativada.
- Excluir conta: bloqueado se houver caixinha nela.
- Excluir transferência reverte os saldos, com a mesma checagem de saldo não negativo.

## Endpoints

- `POST /api/savings` (`accountId`, `name`)
- `GET /api/savings?accountId=` (`accountId` opcional)
- `PATCH /api/savings/{id}` (`name`, `active`)
- `DELETE /api/savings/{id}`: 204 quando exclui, 200 com a caixinha quando inativa

## Migration

`V19__create_savings.sql`:
1. Aborta se houver saldo em `account.savings_balance` ou transferência de caixinha (dados antigos sem caixinha).
2. Cria `savings`.
3. Remove `account.savings_balance`.
4. Adiciona `from_savings_id` e `to_savings_id` em `transfer` e recria `ck_transfer_shape`.

## Verificação

- `./mvnw -DskipTests package`, migrations no banco de teste.
- Roteiro de API com os quatro tipos de transferência, regras de inativa e exclusão, e reversão.
