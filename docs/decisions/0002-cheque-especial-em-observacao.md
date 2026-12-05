# 0002 — Cheque especial

Status: **em observação**, sem mudança de código.
Data: 05/12/2026

## Contexto

A regra atual impede saldo negativo na conta. Isso impede registrar cheque especial.

## Situação

Decisão adiada pelo dono do projeto para uma etapa futura. A regra atual continua valendo.

## Opção recomendada para quando voltar ao tema

Campo `limite` na conta, com saldo mínimo igual a `-limite`, com padrão zero para manter o comportamento atual.
Exige uma migration nova.
