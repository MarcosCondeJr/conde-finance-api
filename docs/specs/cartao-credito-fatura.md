# Spec — Cartão de crédito com fatura (etapa 1 da Fase 5)

Status: **aprovada** em 05/12/2026. Decisão de origem: `docs/decisions/0001-cartao-credito-com-fatura.md`.

## Modelo

- **Cartão (`credit_card`):** descrição, conta vinculada (obrigatória), dia de fechamento (1 a 28), dia de vencimento
  (1 a 28), usuário dono e ativo. A conta vinculada é a padrão no pagamento da fatura.
- **Fatura (`invoice`):** cartão, mês de referência, data de fechamento, data de vencimento, total, data de
  pagamento e conta usada no pagamento.
- **Lançamento:** no crédito, aponta para cartão e fatura e não tem conta. Nos demais métodos, nada muda.

## Regras

- **Fatura da compra:** compra até o dia de fechamento, inclusive, vai para a fatura do mês. Depois, para a seguinte.
- **Vencimento:** sempre no mês seguinte ao fechamento, no dia de vencimento do cartão.
- **Estados:** aberta (até o dia de fechamento, inclusive), fechada (a partir do dia seguinte), paga (com data de
  pagamento). Aberta e fechada são calculadas pela data.
- **Pagamento:** só de fatura fechada e não paga. O débito sai da conta informada, que pode ser diferente da conta
  do cartão. O saldo não pode ficar negativo. Não cria lançamento na conta.
- **Edição e exclusão:** permitidas enquanto a fatura não estiver paga. Mudar a data move o lançamento para a fatura
  correspondente, que também não pode estar paga.
- **Tipo:** lançamento no crédito é sempre despesa.
- **Saldo:** lançamentos no crédito não mexem no saldo das contas.
- **Lançamentos antigos:** os de crédito já existentes continuam com a conta e o saldo como estão.
- **Dias do cartão:** só podem mudar se não houver fatura em aberto ou fechada sem pagamento.
- **Exclusão de cartão:** só sem lançamentos. Com lançamentos, o cartão é inativado.
- **Exclusão de conta:** bloqueada se algum cartão estiver vinculado a ela.

## Endpoints

- `POST /api/credit-card`, `GET /api/credit-card`, `PATCH /api/credit-card/{id}`, `DELETE /api/credit-card/{id}`
- `GET /api/credit-card/{id}/invoices`: faturas do cartão, com total e estado
- `GET /api/invoice/{id}`: fatura com os lançamentos
- `POST /api/invoice/{id}/pay`: recebe `accountId`

## Parcelamento (adendo aprovado)

- Só o crédito é parcelado. Débito e PIX são sempre à vista.
- Cada parcela é um lançamento próprio, com a data da compra somada a 0, 1, 2… meses. Cada parcela cai na fatura da
  sua data, pela regra de fechamento.
- O valor informado é o total. Ele é dividido em parcelas iguais, com centavos de diferença na primeira.
- As parcelas ficam ligadas por um grupo e numeradas (`installmentNumber` de `installmentCount`).
- Número de parcelas: de 1 a 24. Com 1, é compra comum.
- Editar: descrição e categoria valem para o grupo inteiro. Data e valor não podem mudar.
- Excluir: exclui o grupo inteiro.
- Pagar ou alterar qualquer parcela de fatura paga bloqueia a operação no grupo inteiro. Não existe parcela solta.
- Criar com parcela caindo numa fatura já paga é recusado.
- `POST /api/transaction` devolve a primeira parcela. As outras aparecem nas faturas.

## Contrato de lançamento

- Crédito: envia `creditCardId` e não envia `accountId`. Pode enviar `installments` (padrão 1).
- Demais métodos: envia `accountId` e não envia `creditCardId`.
- O front precisa ser ajustado junto.

## Migrations

- `V10__create_credit_card.sql`
- `V11__create_invoice.sql`
- `V12__alter_transaction_credit_card.sql`: adiciona `credit_card_id` e `invoice_id` em `transactions`, deixa
  `account_id` nulo e cria a constraint: lançamento sem cartão precisa de conta, e lançamento com cartão só pode ser
  crédito e não tem conta. Lançamentos de crédito antigos (com conta e sem cartão) passam na constraint.
- `V13__add_installments_to_transaction.sql`: adiciona `installment_group_id`, `installment_number` e
  `installment_count` em `transactions`, com constraint de consistência.

## Verificação

- `./mvnw -DskipTests compile` e `package`.
- Migrations aplicadas num banco de teste separado (`conde_finance_teste`), não no banco de desenvolvimento.
- Fluxos conferidos com chamadas na API: compra, fechamento, pagamento e saldo.
- Testes automatizados ficam para a Fase 3.
