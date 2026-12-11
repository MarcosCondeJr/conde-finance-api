# Spec — Balanço mensal e limite por categoria

Status: **aprovada** (11/12/2026). Branch `feature/balanco-orcamento`.
Complementa `docs/decisions/0004-saldo-caixinhas-e-sobras.md`.

## Decisões

- Compra no crédito conta no **mês da fatura** (mês de fechamento), no balanço e no limite. Ex.: fecha dia 10,
  compra em 05/12 conta em dezembro; compra em 15/12 conta em janeiro. Cada parcela conta no mês da fatura dela.
- Os demais lançamentos contam no mês da data do lançamento. Crédito antigo sem fatura também.
- Limite fixo por categoria de despesa, sem acumular sobra de um mês para o outro.
- Transferências não são gasto nem receita. Guardar e retirar de caixinha aparecem em linhas separadas.

## Etapa 1 — Vencimento da fatura

Hoje o vencimento é sempre no mês seguinte ao fechamento. Passa a ser:

- dia de vencimento **maior** que o de fechamento: vence no **mesmo mês** (fecha 3, vence 10/12);
- dia de vencimento **menor ou igual**: vence no **mês seguinte** (fecha 25, vence 5/01).

Migration V20 recalcula `due_date` das faturas não pagas. As pagas ficam como estão.

## Etapa 2 — Limite por categoria

- **Limite (`category_budget`):** categoria, mês de início, valor. Único por categoria e mês de início.
- O limite de um mês é o registro mais recente com início até aquele mês. Assim, mudar o limite em março não muda
  o que fevereiro mostra.
- Valor vazio (`null`) a partir de um mês = sem limite dali em diante. Valor nunca negativo.
- Só para categoria de despesa.
- Migration V21.

Endpoints (`/api/budget`):

- `GET ?month=yyyy-MM`: limite de cada categoria naquele mês.
- `GET /category/{categoryId}`: histórico de limites da categoria.
- `PUT`: recebe `categoryId`, `startMonth`, `amount`. Cria ou troca o limite que começa naquele mês.
- `DELETE /{id}`: apaga um registro do histórico.

## Etapa 3 — Balanço do mês

`GET /api/monthly-balance?month=yyyy-MM`. Aceita mês futuro, para ver o que já está lançado e previsto.

| Campo | Conta |
|---|---|
| `revenue` | receitas do mês |
| `expense` | despesas do mês, com crédito pelo mês da fatura |
| `result` | `revenue - expense` |
| `savedToSavings` | conta → caixinha no mês |
| `withdrawnFromSavings` | caixinha → conta no mês ("uso de reserva") |
| `pendingRecurring` | despesas recorrentes ativas no mês, ainda não geradas nem puladas |
| `freeToSpend` | `result + withdrawnFromSavings - savedToSavings - pendingRecurring` |
| `categories` | por categoria: tipo, total, limite, restante, % usado e se passou do limite |

- `freeToSpend` responde "quanto ainda posso gastar neste mês" sem contar com o dinheiro já guardado.
- Categoria sem lançamento mas com limite aparece com total 0.
- Transferência entre contas e entre caixinhas fica fora.

## Fora de escopo

- Saldo inicial e final do mês por conta. Os saldos são guardados, não recalculados; isso exige histórico e fica
  para os relatórios (fase 5).
- Regras de quanto guardar e investir (fase 3) e metas (fase 4).
- Telas no frontend.

## Ordem de entrega

Três etapas, cada uma com commit próprio após sua aprovação, testadas no banco `conde_finance_teste`.
