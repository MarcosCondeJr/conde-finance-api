# Spec — Despesas recorrentes, transferências e caixinhas (fase 1 do planejamento)

Status: **aprovada e implementada** na branch `feature/recorrencias-transferencias`, sem commit.
Decisões aprovadas: geração por endpoint; transferência entre contas na fase 1; recorrência não aceita cartão de crédito.
Regras de origem: `docs/decisions/0004-saldo-caixinhas-e-sobras.md`.

## Objetivo

O sistema substitui a planilha como controle único. Esta fase cobre o que faz o saldo bater com o banco:
despesas que se repetem todo mês, e dinheiro que muda de lugar sem ser gasto (caixinha e investimento).

## Caixinhas (saldo separado na mesma conta)

- A conta tem dois saldos: `balance` (transações, já existe) e `savingsBalance` (caixinhas, novo, padrão zero).
- Saldo total da conta = `balance` + `savingsBalance`. Só é exibido; nenhuma regra de lançamento usa o total.
- `savingsBalance` nunca fica negativo.
- Nenhum lançamento (receita ou despesa) mexe em `savingsBalance`. Só transferência mexe.
- Caixinhas com nome (Reserva, Viagem, Moto) ficam para depois. Nesta fase há um único `savingsBalance` por conta.

## Transferências

Entidade `Transfer`: data, valor (positivo), origem, destino, motivo opcional, usuário.

Tipos (sem categoria, sem efeito em receita ou despesa):
- **Conta → caixinha** (mesma conta): `balance` diminui, `savingsBalance` aumenta. Valida saldo de transações.
- **Caixinha → conta** (retirada): `savingsBalance` diminui, `balance` aumenta. Valida saldo da caixinha. Motivo opcional, usado em relatório.
- **Conta → conta**: `balance` da origem diminui, `balance` do destino aumenta. Valida saldo da origem.

Regras:
- Valor maior que zero. Origem e destino do mesmo usuário e ativos.
- Transferência não é editável, só excluível. Excluir reverte o efeito nos saldos, com a mesma checagem de saldo não negativo.
- Retirada de caixinha não é receita. Fica como linha separada ("uso de reserva") na fase de balanço.

Endpoints:
- `POST /api/transfer`
- `GET /api/transfer?startDate&endDate`
- `DELETE /api/transfer/{id}`

## Despesas recorrentes

Entidade `RecurringExpense`: descrição, valor, categoria (tipo EXPENSE), conta de pagamento, dia de vencimento (1 a 28),
mês inicial, mês final opcional, ativa.

Regras:
- Cada mês gera **um** lançamento de despesa na conta, na data do vencimento.
- Cada mês processado fica registrado em `recurring_expense_month` (gerado ou pulado). O `generate` ignora mês registrado.
- Excluir o lançamento gerado **não** faz o mês voltar: o registro fica, sem lançamento (status `REMOVED`).
- Pular mês: registra o mês sem gerar lançamento. Aceita mês futuro, porque não mexe no saldo.
- Reabrir mês: apaga o registro de mês pulado ou removido, para o próximo `generate` gerar de novo. Mês com lançamento existente não reabre.
- Geração **sob demanda**: `POST /api/recurring-expense/generate?month=AAAA-MM`. É idempotente.
- Só gera meses até o mês atual. Lançamento futuro debitaria o saldo antes da hora.
- Valor alterado vale a partir do próximo mês gerado. Lançamentos já gerados não mudam (mesma regra dos lançamentos antigos do cartão).
- Lançamento gerado é um lançamento normal: pode ser editado ou excluído mês a mês.
- Desativar a recorrência para de gerar. Não apaga lançamentos já gerados.
- Recorrência não paga por cartão de crédito. Cartão continua pela fatura.

Endpoints:
- `POST /api/recurring-expense`, `GET /api/recurring-expense`, `PATCH /api/recurring-expense/{id}`, `DELETE /api/recurring-expense/{id}` (exclui só se nunca gerou lançamento; senão, desativa)
- `POST /api/recurring-expense/generate?month=AAAA-MM`
- `GET /api/recurring-expense/{id}/months`: meses processados, com status `GENERATED`, `REMOVED` ou `SKIPPED`
- `POST /api/recurring-expense/{id}/skip?month=AAAA-MM`
- `DELETE /api/recurring-expense/{id}/months/{AAAA-MM}`: reabre o mês

## Migrations

- `V15__add_savings_balance_to_account.sql`: `savings_balance decimal(18,2) not null default 0`, com `check (savings_balance >= 0)`.
- `V16__create_transfer.sql`
- `V17__create_recurring_expense.sql`
- `V18__create_recurring_expense_month.sql`: registro dos meses processados, unique `(recurring_expense_id, reference_month)`,
  `transaction_id` com `on delete set null`. A tabela `transactions` não muda nesta fase.

## Notas da implementação

- Recorrência gerada usa `paymentMethod = DEBIT` (a recorrência não tem método próprio).
- Lançamento gerado debita a conta na hora da geração, mesmo com data de vencimento ainda no futuro do mês atual.
- Geração com saldo insuficiente recusa a geração inteira, para não deixar meses pela metade.
- O `generate` processa todas as recorrências do mês de uma vez. Gerar uma só ainda não existe.
- `endMonth` não pode ser removido por PATCH nesta versão (valor nulo significa "não alterar").

## Decisões em aberto (recomendação em cada uma)

1. **Geração das despesas recorrentes:** sob demanda, por endpoint ou botão (recomendado) ou automática no dia do vencimento?
   Sob demanda deixa você ver antes do saldo mudar. Automática exige job agendado, que ainda não existe.
2. **Transferência entre contas:** incluir na fase 1 (recomendado) ou só caixinha?
   Sem ela, pagar a fatura de uma conta a partir de outra continua funcionando, mas mover dinheiro entre contas não tem registro.
3. **Recorrência paga no cartão de crédito:** não (recomendado) ou sim?
   Sim complica a fatura, porque recorrência viraria lançamento de crédito todo mês.

## Verificação (quando aprovado)

- `./mvnw -DskipTests package`.
- Migrations V15 a V18 aplicadas no banco de teste (já tem V1 a V14).
- Roteiro de API: transferências nos três tipos, saldo negativo recusado, excluir transferência reverte; geração
  idempotente; mês futuro recusado; valor alterado não muda mês já gerado.
- Testes automatizados ficam para a Fase 3.

## Fora desta fase

- Limite por categoria e balanço mensal (fase 2).
- Caixinhas com nome e rendimento (depois).
- Metas e relatórios (fases 4 e 5).
