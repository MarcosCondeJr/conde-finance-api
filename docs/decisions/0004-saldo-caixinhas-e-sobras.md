# 0004 — Caixinhas, sobras e retiradas

Status: **proposta**, aguardando aprovação. Nenhuma implementação feita.
Data: 08/12/2026

## Contexto

O dono do projeto usa caixinhas (reserva, viagem, moto) e investimento separados do saldo de transações, mas dentro da mesma conta bancária. Também retira dinheiro das caixinhas para cobrir meses negativos.

## Decisões propostas

1. **Caixinha dentro da mesma conta.** O saldo da conta tem duas partes: saldo de transações e saldo de caixinhas. Saldo total = soma das duas. Balanço mensal e orçamento usam só o saldo de transações.
2. **Transferência para caixinha não é gasto nem receita.** Só muda a parte do saldo. Fica fora de todos os totais de despesa e receita.
3. **Retirada de caixinha não é receita.** Vai para a parte de transações, mas aparece no balanço em linha separada ("uso de reserva"). Assim o relatório não parece melhor do que o mês foi de fato.
4. **Saldo de caixinha nunca negativo.** Mesma regra do saldo de conta.
5. **Sobra do mês não tem regra própria.** Se sobra dinheiro na parte de transações, ele fica como saldo e carrega para o mês seguinte. Orçamento é sempre limite fixo por categoria, sem acumulado. Para reservar a sobra, a pessoa transfere para uma caixinha.
6. **Retirada tem motivo opcional** (ex.: "habilitação"), usado só em relatório.

## Fora de escopo agora

- Rendimento de caixinha (juros). Entra quando a pessoa quiser acompanhar rentabilidade.
- Metas, que dependem das caixinhas. Ficam para a fase 4.

## Próximo passo

Aprovar ou ajustar as decisões acima. Depois, escrever a spec da fase 1 (recorrências e transferências), que inclui a parte de caixinha.
