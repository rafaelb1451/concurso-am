# Integração PagBank

Gateway único desde 12/2026 (a conta do Asaas foi encerrada). Código: `integration/payment/PagBankGateway.java`.
Documentação oficial: <https://developer.pagbank.com.br> (toda página tem versão `.md`).

## Ambientes

| | Sandbox | Produção |
|---|---|---|
| Checkout | `https://sandbox.api.pagseguro.com` | `https://api.pagseguro.com` |
| Pagamentos Recorrentes | `https://sandbox.api.assinaturas.pagseguro.com` | `https://api.assinaturas.pagseguro.com` |
| Token | [Portal do Desenvolvedor](https://portaldev.pagbank.com.br/) > Tokens | Conta PagBank > Vendas > Integrações > Gerar Token |

As duas APIs usam o mesmo token (`Authorization: Bearer`). A URL de recorrência acompanha `PAGBANK_BASE_URL`;
`PAGBANK_ASSINATURAS_BASE_URL` só serve para forçar outra. O endereço de produção da recorrência não está na
documentação: foi deduzido do de sandbox, e o servidor responde igual.

Requisitos da conta: **PJ, tipo Vendedor** (a API de recorrência não atende pessoa física) e **homologação
aprovada** para produção.

## Fluxo

1. `POST /checkouts` com `reference_id = usuario:<id>:plano:<codigo>:assinatura:<id>`. O aluno vai para o link `rel=PAY`.
   - **Pix**: pagamento avulso de um período.
   - **Cartão**: leva `recurrence_plan`. O PagBank cobra na hora e abre a assinatura sozinho. Uma parcela só.
2. O PagBank avisa em `POST /api/webhooks/pagbank`. **Só o webhook libera acesso.**
3. Renovações, atrasos e cancelamentos chegam da API de recorrência, na mesma rota.

O checkout devolve o id do **plano** (`PLAN_`), não o da assinatura (`SUBS_`). Cada checkout cria um plano próprio,
guardado em `assinaturas.gateway_plano_id`; é ele que casa a renovação com o aluno.

## Webhooks: dois cadastros diferentes

| Aviso | Onde se cadastra |
|---|---|
| Pagamento do checkout | vai em cada checkout (`payment_notification_urls`); automático |
| Assinatura recorrente | uma vez por conta: `PUT /preferences/notifications`, feito por `scripts/trocar-credenciais-pagbank.sh` |

Sem o segundo, a primeira cobrança libera o acesso, mas **a renovação não**. A URL tem no máximo 100 caracteres.

Autenticidade (basta uma; sem token configurado, recusa tudo):

- `x-authenticity-token` = SHA-256 hex de `{token}-{corpo}`;
- `x-payload-signature` = ECDSA/SHA-256 do corpo, conferida com `GET /public-keys?type=webhook` (em cache). Em 23/12/2026 essa rota
  respondia 403 no sandbox mesmo com token válido; o modelo em uso no checkout é o primeiro.

| Evento | Efeito |
|---|---|
| Cobrança `PAID` (com o valor do plano) | ATIVA |
| `subscription.recurrence` com status `ACTIVE` | ATIVA, mais um período |
| `recurrence`/`updated` com `OVERDUE` ou `PENDING_ACTION` | EM_ATRASO, 5 dias de carência |
| `subscription.canceled`, `.expired`, `.suspended` | CANCELADA, acesso até o fim do período pago |
| Estorno total da cobrança do checkout | EXPIRADA na hora |
| Estorno parcial, checkout expirado, recusa | só registra |

O período conta até o fim do dia do pagamento, para o acesso não cair antes de a renovação ser cobrada.
O PagBank não manda id de evento: a chave de idempotência é montada com cobrança + status (ou assinatura + evento + data).

## Cancelamento

"Cancelar" chama `PUT /subscriptions/{id}/cancel`. Se o PagBank não confirmar, o aluno vê erro e a assinatura
continua ativa no app: melhor do que dizer que cancelou e o cartão seguir cobrado. Excluir a conta também cancela.
Na troca de plano a ativação não é desfeita; se o cancelamento do plano antigo falhar, sai `COBRANCA DUPLA` como
`ERROR` no log (e no relatório diário).

**Estornar não cancela a recorrência**: ao devolver o dinheiro pelo painel, cancele também a assinatura. O estorno de
uma *renovação* pode não vir com a nossa referência; nesse caso revogue o acesso em Admin.

## O que ainda falta confirmar no sandbox

Já confirmado em 23/12/2026: o sandbox cria checkout Pix e cartão recorrente (201), com parcela única, e devolve
`recurrence_plan.id`. Falta pagar um checkout de teste para confirmar o resto. A documentação não descreve estes pontos; o código cobre as alternativas, mas só o teste real confirma:

- [ ] o pedido (`ORDE_`) do webhook traz o `reference_id` que mandamos no checkout;
- [ ] qual das duas assinaturas de webhook cada API envia;
- [ ] `subscription.recurrence` chega na renovação, com `status` `ACTIVE` e `updated_at` da cobrança;
- [ ] o cancelamento funciona para assinatura aberta pelo checkout (a documentação só cita o painel).

## Homologação

[Formulário](https://app.pipefy.com/public/form/2e56YZLK), até 4 dias úteis. Exige anexo `.txt`, `.pdf` ou `.json` com os
requests e responses **reais** do sandbox. `node tools/homologacao-pagbank.mjs` gera o anexo.
Marcar: *Desenvolvimento próprio*; *Checkout PagBank* e *API Pagamento Recorrente*.

## Assinantes do Asaas

A migration `V25` passa as ativas para CANCELADA: o acesso continua até o fim do período pago, e depois é preciso
assinar de novo. O PagBank não importa o cartão salvo no Asaas.
