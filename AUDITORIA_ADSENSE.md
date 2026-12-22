# Auditoria Google AdSense — QB Concurso

Data: 09/12/2026. Base: código do repositório, 364 URLs do sitemap de produção e teste em navegador.
Os itens "Conforme (código)" estão prontos no repositório e **só valem em produção depois do deploy**.

**Resumo:** a parte técnica está pronta para o pedido de revisão. O conteúdo também foi
refeito: a repetição entre certames acabou e nenhuma página de material tem menos de 285 palavras. Nada disso garante
a aprovação, que depende da avaliação do Google.

## 1. Stack e estado atual

- React 19 + Vite (SPA em `/`), Spring Boot 4 / Java 21, PostgreSQL 16, Caddy (HTTPS) na Oracle Cloud.
- Páginas públicas em HTML do servidor (`backend/.../seo/SeoController.java`): 115 páginas de material
  (19 por disciplina e 96 próprias de um certame; no app seguem 269 materiais), 60 matérias,
  29 editais, listas, `/planos`, `/faq`, `/sobre` e `/contato`.
- Estáticas: `/termos.html` e `/privacidade.html`. Geradas: `/robots.txt`, `/sitemap.xml` e `/ads.txt`.

## 2. Bloqueadores críticos

| # | Bloqueador | Situação |
|---|---|---|
| 1 | Materiais curtos: a mediana era de 104 palavras, com 264 de 269 abaixo de 300 | Corrigido: mediana de 507 palavras; a menor das 115 tem 285 |
| 2 | Materiais repetidos: 81 páginas eram quase iguais a outra (mais de 50% do texto) | Corrigido: 173 endereços viraram 19 páginas, com 301 |
| 3 | Páginas de matéria com 2 questões sem gabarito; 37 de 60 com menos de 300 palavras | Corrigido em 10/12/2026: cada página traz assuntos mais cobrados, lista de assuntos com contagem e 4 questões de amostra (sem gabarito, como manda o produto). 59 de 60 passam de 300 palavras; só `historia-e-geografia-do-tocantins` tem 235 |
| 4 | Política de privacidade negava publicidade e descrevia errado a sessão | Corrigido; falta revisão jurídica |
| 5 | Sem consentimento de cookies e sem `ads.txt` | Corrigido |
| 6 | CSP impedia o AdSense | Corrigido só nas páginas com anúncio |

## 3. Tabela de auditoria

### A. Conteúdo e políticas

| Item | Status | Evidência | Ação |
|---|---|---|---|
| Originalidade e profundidade | Conforme | Uma página por disciplina (`materiais-unificados.json`) e materiais próprios refeitos com base em lei e edital | Rever os guias quando sair edital novo |
| Títulos duplicados | Conforme (código) | 109 páginas dividiam o título; agora ele leva o certame | — |
| Título "comentada" em resumo curto | Conforme (código) | `SeoController.material` | — |
| Autoria e qualificação (EEAT) | Parcial | `/sobre` identifica a empresa (CNPJ, endereço, e-mail) como responsável; nenhuma pessoa é nomeada | Se houver um responsável técnico com formação, nomear em `/sobre` |
| Uso de IA na redação | Conforme | `/sobre` declara o uso de IA na redação e como o conteúdo é conferido | Manter igual à prática real |
| Fontes | Conforme | Materiais mostram a fonte; questões mostram banca, ano e órgão | — |
| Conteúdo proibido ou restrito | Requer melhoria | Crimes, drogas e armas aparecem em contexto jurídico e educativo. Não houve leitura questão a questão | Olhar por amostragem as páginas de matéria penal |
| Direitos autorais | Requer melhoria | Provas oficiais reproduzidas; termos (seção 5) tratam do tema | Validar com jurídico; `/contato` aceita reclamações |
| Headings | Conforme | Um H1 por página pública, com H2 abaixo | — |

### B. Páginas essenciais

| Item | Status | Evidência | Ação |
|---|---|---|---|
| Sobre | Conforme (código) | `/sobre` | Preencher o responsável (TODO no código) |
| Contato | Conforme (código) | `/contato`: e-mail e caminho para o formulário da Ajuda | Conferir se a caixa recebe mensagens |
| Política de Privacidade | Conforme (código) | `/privacidade.html`, seção 5 | Revisão jurídica |
| Termos | Conforme | `/termos.html` | — |
| Links no rodapé | Conforme (código) | `HtmlPaginas.java`, `SiteHeader.tsx` | — |

### C. Técnico

| Item | Status | Evidência | Ação |
|---|---|---|---|
| HTTPS, redirecionamento, HSTS | Conforme | HTTP → HTTPS (308), `www` → raiz (301) | — |
| Celular | Conforme | Sem rolagem lateral nas páginas testadas; links do rodapé aumentados | — |
| robots.txt | Conforme | Só `/api/` e `/admin` bloqueados | — |
| sitemap.xml | Conforme | 364 URLs, todas com 200; incluídas Sobre, Contato e legais | — |
| ads.txt | Conforme (código) | Só comentários até haver ID | Preencher `ADSENSE_PUBLISHER_ID` |
| Canonical, title, description, OG | Conforme (código) | Faltava canonical nas legais e imagem OG nas do servidor | — |
| Links quebrados | Conforme | Nenhum link interno quebrado na varredura | — |
| Página 404 | Conforme (código) | Navegador via JSON ou a tela padrão do Spring; agora vê a página do site | — |
| Idioma | Conforme (código) | A home enviava `Content-Language: en-US` | — |
| Links da home para o conteúdo | Conforme (código) | A home não apontava para editais, materiais e matérias | — |

### D. Privacidade e consentimento

| Item | Status | Evidência | Ação |
|---|---|---|---|
| Aceitar / rejeitar | Conforme (código) | `publicidade/consentimento.js`; botões com o mesmo peso | — |
| Bloqueio antes do aceite | Conforme (código) | Testado: zero requisições ao Google antes do aceite e depois da recusa | — |
| Revogar | Conforme (código) | "Preferências de cookies" no rodapé das páginas com anúncio | — |
| CMP certificada (EEE, Reino Unido, Suíça) | **Pendente** | O aviso próprio não é certificado | Ver seção 5, passo 6 |
| Google Fonts | Requer melhoria | O navegador envia o IP ao Google; já consta na política | Opcional: hospedar as fontes no site |

O aviso só aparece nas páginas que têm anúncio. Com anúncios desligados não há cookie opcional a pedir.

### E. Performance

Emulação de celular com rede e CPU lentas, antes das mudanças: LCP entre 0,2 e 2,1 s, CLS até 0,001.
Com os espaços de anúncio (script do Google simulado), o CLS continuou zero. **Não medidos:** INP e o peso
real dos anúncios. As páginas do servidor não usam JavaScript nem imagens; o script principal do app tem
106 kB comprimido.

### F. Preparação para o AdSense

| Item | Status | Onde |
|---|---|---|
| Verificação por meta tag | Conforme (código) | Home: `vite.config.ts`. Demais páginas: `Anuncios.metaVerificacao` |
| Blocos: artigo, lista e lateral | Conforme (código) | `seo/Anuncios.java` |
| Desligado por padrão | Conforme (código) | `ADSENSE_HABILITADO=false` |

## 4. Como funciona

- **Onde há anúncio:** `/materiais/{slug}`, `/materias/{slug}` e `/editais/{certame}`. No máximo dois blocos.
- **Onde nunca há:** app, prática grátis, planos, checkout, páginas institucionais, para quem está logado e em
  página com menos de 300 palavras. Depois da revisão dos materiais, 114 das 115 páginas de material têm ao menos 300 palavras só no texto.
- **CSP:** as páginas com anúncio usam CSP com nonce, única que o AdSense aceita
  ([ajuda do Google](https://support.google.com/adsense/answer/16283098)). O resto mantém a CSP fechada do
  `Caddyfile`; o `?` nele faz o Caddy respeitar a do app quando ela existe.
- **GPC / Não rastrear** valem como recusa enquanto a pessoa não aceitar por conta própria.

| Variável (`.env` da VM) | Padrão | Uso |
|---|---|---|
| `ADSENSE_PUBLISHER_ID` | vazio | `ca-pub-` + 16 dígitos. Sozinho só ativa `ads.txt` e meta tag |
| `ADSENSE_HABILITADO` | `false` | Liga aviso e blocos. Só depois da aprovação |
| `ADSENSE_SLOT_ARTIGO` / `_LISTA` / `_LATERAL` | vazio | Número de cada bloco; vazio = não aparece |

Na home a meta tag entra no build: variável `VITE_ADSENSE_PUBLISHER_ID` no GitHub (Settings → Secrets and
variables → Actions → Variables). É opcional, porque o `ads.txt` também verifica o site.

## 5. Checklist para pedir a revisão

**Conteúdo**
- [x] Juntar os materiais repetidos, com redirecionamento 301 dos endereços antigos.
- [x] Aprofundar os materiais curtos (10/12/2026).
- [ ] Decidir se as páginas de matéria mostram mais questões, com gabarito e comentário.
- [ ] Completar `/sobre` com o responsável pelo conteúdo.

**Jurídico**
- [ ] Revisar a seção 5 da política e o uso das provas oficiais.
- [ ] Avisar os usuários da mudança na política.

**Infraestrutura e aprovação**
1. [x] Fazer o deploy (10/12/2026). O `Caddyfile` mudou, e o deploy não recarrega o Caddy. Na VM:
   `docker compose up -d --force-recreate caddy`
2. [x] Conta criada e site `qbconcurso.com.br` adicionado.
3. [x] `ADSENSE_PUBLISHER_ID` preenchido no `.env` da VM em 10/12/2026; `/ads.txt` e a meta tag das páginas públicas conferidos. A home (SPA) só ganha a meta tag com `VITE_ADSENSE_PUBLISHER_ID` no GitHub.
4. [x] Verificado, revisado e aprovado pelo Google (10/12/2026).
5. [ ] Enviar o sitemap no Search Console e conferir se as páginas estão indexadas.
6. [ ] Aprovado: criar a mensagem para EEE, Reino Unido e Suíça em "Privacidade e mensagens". É a CMP
       certificada do próprio Google, entregue pelo script do AdSense; nesses países ela aparece depois do
       aceite no nosso aviso. Conferir com uma visita de lá. Outra CMP entra no lugar de `consentimento.js`.
7. [x] Blocos criados e ligados em 10/12/2026 (`ADSENSE_HABILITADO=true`, slots artigo, lista e lateral no `.env` da VM; anúncios só em páginas públicas de conteúdo). Pendente: conferir que os anúncios automáticos seguem desligados no painel. Texto original do passo: criar os blocos, preencher os slots, manter os **anúncios automáticos desligados** (eles ignoram as
       posições definidas aqui) e só então usar `ADSENSE_HABILITADO=true`.
8. [ ] Testar com uma visita real. Nunca clicar nos próprios anúncios.

## 6. Dúvidas em aberto

1. Quem assina o conteúdo, e com que qualificação?
2. O site declara o uso de IA na redação dos comentários?
3. Publicar gabarito e comentário nas páginas abertas é aceitável para o modelo de assinatura?
4. A renda de anúncios compensa disputar atenção com a venda dos planos nas mesmas páginas?

## 7. Testes

Backend: 219 testes passando (`AnunciosIntegrationTest`, `SeoIntegrationTest`, `MateriaisUnificadosTest`). Frontend: 91 passando
(`consentimento.test.ts`), tipos e build sem erro. Não existe script de lint. A combinação Caddy + app foi
testada com o `Caddyfile` real. **Não testado:** AdSense verdadeiro, que depende de conta aprovada.

## 8. Diagnóstico de 15/12/2026: "o anúncio não aparece"

Teste em produção com navegador (Playwright): o aviso de cookies aparece, o "Aceitar" carrega
`adsbygoogle.js`, a página recebe `com-anuncios` e o Google responde às três requisições de bloco com
`data-ad-status="unfilled"` (anúncio pedido, nenhum devolvido). Ou seja, **o código, a CSP, o `ads.txt`,
o publisher e os slots estão certos**; o que falta está do lado do Google. Causas prováveis, em ordem:

1. Blocos criados em 10/12/2026: o AdSense leva de horas a alguns dias para começar a preencher blocos novos.
2. Conta aprovada, mas pagamento/endereço/telefone (PIN) pendentes no painel do AdSense.
3. Pouco tráfego e pouca história do site: o leilão tem poucos anunciantes até o domínio ganhar histórico.
4. Visitante sem aceite do aviso, com GPC / Não rastrear, ou com bloqueador de anúncio: não carrega nada.
5. Anúncios automáticos ainda ligados no painel (passo 7) ou mensagem de consentimento (passo 6) pendente.

Conferir no painel: Sites → status do site, Pagamentos, Anúncios → Por bloco, Privacidade e mensagens.
Na página só aparece o rótulo "Publicidade" e o espaço em branco enquanto o Google devolve `unfilled`.
`/editais/dpe-am-ti` não tinha anúncio por não ter material (menos de 300 palavras); com os materiais de
15/12/2026 passa a ter.

## 9. Rastreio de 21/12/2026

Produção: 234 endereços no sitemap e 243 com os links internos, todos com 200; nenhum título ou descrição repetido,
nenhum `noindex` no sitemap. Corrigido no código (vale depois do deploy): JSON-LD inválido nas páginas de material,
404 em endereço com barra no fim e `/favicon.ico` ausente.

Conferido em produção depois do deploy: 249 endereços, todos 200; JSON-LD válido e meta `google-adsense-account` presente
(a variável `VITE_ADSENSE_PUBLISHER_ID` foi criada no GitHub). O `401` de `/api/usuario` no console da home é esperado:
é assim que o app descobre que o visitante não está logado.

As páginas de edital levavam de 3 a 9 s com o banco ampliado (contagem do banco refeita por matéria e assuntos
normalizados por material). Corrigido em `SeoController.edital`, `EditalService` e `MaterialPdfService`.
