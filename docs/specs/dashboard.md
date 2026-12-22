# Spec — endpoint de dashboard (`conde-finance-api`)

Status: **implementada** na branch `feature/dashboard`, aguardando teste do front.
Origem: pedido do front (`app-conde-finance`, spec `docs/specs/dashboard.md`).
Branch sugerida: `feature/dashboard`, a partir de `develop`.

## Objetivo

Um endpoint só que devolve tudo o que a tela inicial precisa: totais do mês, série de 6 meses, saldo de cada conta com caixinha, e as 5 maiores despesas do mês. O front faz uma chamada por troca de mês e calcula o filtro de saldo (tudo, só contas, só caixinhas) sem nova requisição.

## Endpoint

`GET /api/dashboard?month=yyyy-MM`

- `month` obrigatório, formato `yyyy-MM`, no mesmo padrão de `/api/monthly-balance`.
- Aceita qualquer mês, inclusive futuro (o front bloqueia mês futuro; o back não precisa recusar).
- Só dados do usuário logado.
- Mês inválido ou ausente: 400, com a mesma forma de erro usada nos outros endpoints.
- Não há paginação. O resultado é sempre completo.

## Resposta

```json
{
  "month": "2026-12",
  "totals": {
    "revenue": 0.00,
    "expense": 0.00,
    "transactionCount": 0
  },
  "monthlySeries": [
    { "month": "2026-07", "revenue": 0.00, "expense": 0.00 }
  ],
  "accounts": [
    {
      "id": 1,
      "description": "Conta corrente",
      "bankName": "Nubank",
      "balance": 0.00,
      "savingsBalance": 0.00,
      "active": true
    }
  ],
  "topExpenseCategories": [
    { "categoryId": 3, "name": "Alimentação", "total": 0.00, "percent": 0.00 }
  ]
}
```

Valores monetários: número com 2 casas decimais (mesmo padrão dos outros DTOs).

## Regras de cada bloco

### `totals`

- `revenue` e `expense`: a mesma regra de `GET /api/monthly-balance`. Reutilizar `TransactionRepository.sumByCategoryInMonth` (ou a lógica do `MonthlyBalanceService`), separando categorias de receita e de despesa. Não duplicar a regra de crédito.
- Crédito conta no mês da fatura (`referenceMonth`). Lançamento sem fatura conta na data.
- Transferências não entram em nenhum total.
- `transactionCount`: quantidade de lançamentos (linhas de `transaction`) que entram na regra acima. Parcelas contam cada uma no seu mês de fatura. Transferências não contam.
- Os totais devem bater com `GET /api/monthly-balance?month=` no mesmo mês. Se não baterem, é bug.

### `monthlySeries`

- 6 meses terminando no mês pedido, do mais antigo ao mais recente. Ex.: `month=2026-12` gera de `2026-07` a `2026-12`.
- Cada mês usa a mesma regra de `totals.revenue` e `totals.expense`.
- Meses sem movimento aparecem com zero. Não omitir.
- Pode ser feito com 6 chamadas à agregação ou com uma consulta agrupada por mês. Escolher a que mantiver a regra de crédito em um só lugar.

### `accounts`

- Todas as contas do usuário, ativas e inativas. O filtro de ativas fica no front.
- `balance`: saldo atual da conta (campo `balance`). Não é calculado por mês.
- `savingsBalance`: soma das caixinhas da conta (campo formula já existente em `Account`). Não é calculado por mês.
- `description` pode ser nulo; o front faz o fallback para `bankName`.
- Não incluir a caixinha em `balance`.

### `topExpenseCategories`

- Só categorias de tipo `EXPENSE` com total maior que zero no mês.
- Ordenar pelo total, decrescente. Até 5 itens. Se não houver despesa, lista vazia.
- `percent` = `total / totals.expense × 100`, com 2 casas decimais. Se `totals.expense` for zero, lista vazia (não chega a calcular percentual).
- Usar o mesmo mês e a mesma regra de crédito.

## Fora de escopo

- Filtro de saldo no back. O front filtra pelo campo que já vem.
- Saldo por mês histórico. Os saldos são os atuais (decisão já registrada no balanço mensal: saldos são guardados, não recalculados).
- Gráfico de transferências.
- Novas migrações de banco. Nenhum campo novo é necessário.

## Arquivos previstos (API)

- `controller/DashboardController.java` (novo), `@RequestMapping("api/dashboard")`, `@GetMapping`.
- `service/DashboardService.java` (novo). Reaproveitar regras de `MonthlyBalanceService` e `TransactionRepository.sumByCategoryInMonth`.
- `dto/dashboard/DashboardResponseDTO.java` e DTOs internos (`DashboardTotalsDTO`, `MonthlySeriesItemDTO`, `DashboardAccountDTO`, `TopExpenseCategoryDTO`), como records.
- Repositório: contagem de lançamentos no mês, com a mesma regra da soma (`transactionCount`). Feita como coluna extra (`count(t)`) em `TransactionRepository.sumByCategoryInMonth`, para a regra de crédito ficar numa consulta só.
- `AccountRepository.findAllByUserIdOrderByIdAsc`, carregando o banco junto, para listar todas as contas sem paginação.

## Testes

- Sem testes automatizados no repositório por enquanto (ficam para a Fase 3). Conferido à mão no banco de teste `conde_finance_teste` (nunca no `conde_finance`):
  - Cálculo de `percent`, ordenação e limite de 5 itens.
  - Compra no crédito após o fechamento entra no mês da fatura, em `totals`, `monthlySeries` e `topExpenseCategories`.
  - Parcelada: cada parcela cai no mês da sua fatura.
  - Transferência entre conta, caixinha e outra conta não altera nenhum total nem a contagem.
  - Mais de 10 contas e mais de 10 categorias de despesa: todas retornam.
  - Conta inativa aparece com `active: false`.
  - Mês sem movimento: totais zero, série com zeros, lista de categorias vazia.
  - `totals.revenue` e `totals.expense` iguais aos de `GET /api/monthly-balance` no mesmo mês.
- `./mvnw -DskipTests package` compila sem erro.

## Entrega

- Spec em `docs/specs/dashboard.md` na API, no mesmo commit da primeira etapa.
- Um commit por funcionalidade: (1) contagem de lançamentos, (2) serviço e totais, (3) série e contas, (4) top categorias, (5) controller. Não adicionar trailer de coautoria.
- Não fazer merge em `develop` sem aprovação do dono.
- Avisar o front quando a branch estiver pronta para teste, com o JSON de exemplo de um mês real do banco de teste.
