# 0001 — Cartão de crédito com fatura

Status: **decidido**, spec aprovada (`docs/specs/cartao-credito-fatura.md`), implementado na branch
`feature/cartao-credito-fatura`, sem commit.
Data: 05/12/2026

## Contexto

`PaymentMethod.CREDIT` desconta o saldo da conta no momento da compra. Para quem usa cartão, o saldo fica
diferente do dinheiro real, porque o débito só acontece quando a fatura é paga.

## Decisão

Tratar o cartão de crédito com fatura: a compra no crédito vira um lançamento vinculado a uma fatura, e o saldo
da conta bancária só muda quando a fatura é paga.

## Alternativas consideradas

- Manter o débito imediato: simples, mas o saldo continua fora da realidade para quem usa cartão.
- Fatura com cartão como tipo de conta: evita entidade nova, mas mistura o conceito de conta bancária com o de
  cartão.

## Consequências

- Exige nova entidade para cartão e para fatura, com migrations novas.
- O saldo da conta bancária passa a mudar só no pagamento da fatura.
- Lançamentos no crédito não entram no saldo até a fatura ser paga.

## Ajuste da spec

Cada cartão tem uma conta vinculada obrigatória, usada como padrão no pagamento da fatura. O pagamento pode
debitar outra conta.
