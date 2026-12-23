// Gera o anexo da homologação do PagBank: chama o SANDBOX de verdade e grava requests e responses.
//
//   PAGBANK_TOKEN=<token de sandbox> node tools/homologacao-pagbank.mjs [arquivo.txt]
//
// Só fala com o sandbox (nenhuma cobrança real). O token não vai para o arquivo.
// Pagamento e renovação acontecem na página do PagBank: depois de pagar os links impressos no fim,
// acrescente ao anexo os webhooks recebidos (tabela eventos_pagamento, coluna payload).
import { writeFileSync } from 'node:fs'

const token = process.env.PAGBANK_TOKEN
if (!token) {
  console.error('Defina PAGBANK_TOKEN com o token de SANDBOX.')
  process.exit(1)
}
const saida = process.argv[2] ?? 'homologacao-pagbank.txt'
const API = 'https://sandbox.api.pagseguro.com'
const SITE = 'https://qbconcurso.com.br'
const linhas = [`QB Concurso - testes no sandbox do PagBank - ${new Date().toISOString()}`]
let falhas = 0

async function chamar(titulo, metodo, url, corpo) {
  const r = await fetch(url, {
    method: metodo,
    headers: { Authorization: `Bearer ${token}`, 'Content-Type': 'application/json', Accept: 'application/json' },
    body: corpo ? JSON.stringify(corpo) : undefined,
    signal: AbortSignal.timeout(30_000),
  })
  const texto = await r.text()
  let json = null
  try { json = JSON.parse(texto) } catch { /* resposta sem JSON: vai como veio */ }
  linhas.push('', `=== ${titulo}`, `REQUEST  ${metodo} ${url}`, 'Authorization: Bearer ***',
    corpo ? JSON.stringify(corpo, null, 2) : '(sem corpo)', '',
    `RESPONSE HTTP ${r.status}`, json ? JSON.stringify(json, null, 2) : texto)
  if (!r.ok) falhas++
  console.log(`${r.ok ? 'OK    ' : 'FALHOU'} HTTP ${r.status}  ${titulo}`)
  if (!r.ok) console.log(`       ${texto.slice(0, 300)}`)
  return json
}

function checkout(metodo) {
  const base = {
    reference_id: `usuario:1:plano:BASICO:assinatura:${metodo === 'PIX' ? 1 : 2}`,
    expiration_date: new Date(Date.now() + 86_400_000).toISOString(),
    customer: {
      name: 'Maria Souza', email: 'maria.teste@exemplo.com', tax_id: '24971563792',
      phone: { country: '+55', area: '92', number: '987654321' },
    },
    items: [{ reference_id: 'BASICO', name: 'QB Concurso - Básico', quantity: 1, unit_amount: 2990 }],
    payment_methods: [{ type: metodo }],
    redirect_url: `${SITE}/?assinatura=sucesso`,
    return_url: `${SITE}/?assinatura=cancelado`,
    notification_urls: [`${SITE}/api/webhooks/pagbank`],
    payment_notification_urls: [`${SITE}/api/webhooks/pagbank`],
  }
  if (metodo === 'PIX') return base
  return {
    ...base,
    payment_methods_configs: [{ type: 'CREDIT_CARD', config_options: [{ option: 'INSTALLMENTS_LIMIT', value: '1' }] }],
    recurrence_plan: { name: `QB Básico ${base.reference_id}`, interval: { unit: 'MONTH', length: 1 } },
  }
}

const pix = await chamar('Criar checkout - Pix (avulso)', 'POST', `${API}/checkouts`, checkout('PIX'))
const cartao = await chamar('Criar checkout - Cartão recorrente', 'POST', `${API}/checkouts`, checkout('CREDIT_CARD'))
if (cartao?.id) await chamar('Consultar checkout', 'GET', `${API}/checkouts/${cartao.id}`)

writeFileSync(saida, linhas.join('\n') + '\n')
console.log(`\nAnexo: ${saida}${falhas ? ` (${falhas} chamada(s) com erro: corrija antes de enviar)` : ''}`)
for (const [nome, c] of [['Pix', pix], ['Cartão', cartao]]) {
  const link = c?.links?.find((l) => l.rel === 'PAY')?.href
  if (link) console.log(`Pagar o teste de ${nome}: ${link}`)
}
process.exit(falhas ? 1 : 0)
