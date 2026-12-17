# 0003 — `transactionType` derivado da categoria

Status: **decidido** (opção B), a executar depois da etapa do cartão de crédito.
Data: 05/12/2026

## Contexto

`transactionType` sempre é igual ao `categoryType` da categoria. O campo é redundante, mas o front ainda o envia.

## Decisão

Remover a coluna `transaction_type` agora, com migration própria, e tirar o campo do request e da resposta. O tipo
passa a vir sempre da categoria.

## Alternativas consideradas

- Manter a coluna e a validação atual até o front parar de enviar o campo: mais seguro para o front, mas mantém a
  redundância por tempo indefinido.

## Consequências

- Exige migration de remoção da coluna e mudança de contrato da API.
- O front precisa parar de enviar `transactionType` na mesma entrega.
