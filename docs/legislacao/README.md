# Fontes oficiais da legislação do Amazonas

Textos extraídos do portal oficial **Legisla.Am** (Imprensa Oficial do Estado do Amazonas):
`https://legisla.imprensaoficial.am.gov.br`

Extraídos em **24/11/2026** por script (`tools/baixar-legislacao.py`). São fontes primárias: é
contra eles que as questões de Legislação Institucional devem ser conferidas.

## Disponíveis

| Arquivo | Norma | Artigos | Uso |
|---|---|---|---|
| `lei-3514-2010.txt` | Lei Estadual **3.514/2010** — organização básica da PMAM | 55 | hierarquia, órgãos, Estado Maior, Comandante-Geral |
| `constituicao-estado-amazonas.txt` | **Constituição do Estado do Amazonas** | 456 | art. 79 (justiça militar), competências, segurança pública |
| `lei-4-044-2014.txt` | Lei Estadual **4.044/2014** — carreira de praças (promoção) | 32 | antiguidade, bravura, especial, post mortem; QEA/QNA; vagas |
| `lei-1-154-1975.txt` | Lei Estadual **1.154/75** — Estatuto dos Policiais Militares do AM | 200 | hierarquia, círculos hierárquicos, ética e deveres, licença especial (art. 65, red. Lei 2.199/1993), promoção (arts. 58-59) |

## Não disponível

Nenhuma norma essencial em falta. Se aparecer tema sem base, registre no README antes de afirmar.

> A Lei 1.154/75 não está no portal Legisla.Am (a base de 1975 salta da lei 1.147 para a 1.158).
> O texto veio do **SAPL da Assembleia Legislativa do AM** (`https://sapl.al.am.leg.br/norma/5603`)
> em PDF e foi extraído com PyMuPDF. O PDF está em `lei-1-154-1975-pdf.txt` (texto bruto por página).

## Como o portal organiza os endereços

```
/diario_am/{categoria}/{ano}/{mes}/{pagina}     ← texto integral de uma norma
/diario_am/{categoria}/{ano}/{mes}              ← listagem do mês (títulos)
/diario_am/{categoria}/{ano}                    ← listagem do ano (paginada)
```

Categorias: `10` leyes complementares · `11` leyes delegadas · `12` **leis ordinárias** ·
`41533` leis promulgadas · `41534` decretos legislativos · `41535` decretos numerados.

A listagem de mês traz cada título num `<h5>` seguido de um link "Texto integral" — é assim que o
script localiza a norma pelo número.

## Regras de uso

1. **A lei é a fonte primária** para estes cargos (a banca cobra lei seca).
2. Só cite artigo quando o texto estiver aqui e você tiver lido o dispositivo.
3. Se a norma não está na base, marque a questão como **sem fonte** em vez de afirmar.
4. Ao atualizar: rode o script e confira a data de extração no topo deste arquivo.

## Normas federais do certame ANPD (Edital nº 1 de 2026)

| Arquivo | Fonte (acesso em 21/12/2026) |
|---|---|
| `marco-civil-lei-12965-2014.txt` | https://www.planalto.gov.br/ccivil_03/_ato2011-2014/2014/lei/l12965.htm |
| `decreto-12880-2026-eca-digital.txt` | https://www.planalto.gov.br/ccivil_03/_ato2023-2026/2026/decreto/d12880.htm |
| `decreto-12975-2026.txt` | https://www.planalto.gov.br/ccivil_03/_ato2023-2026/2026/decreto/d12975.htm |
| `decreto-12976-2026.txt` | https://www.planalto.gov.br/ccivil_03/_ato2023-2026/2026/decreto/d12976.htm |
| `decreto-12881-2026-estrutura-anpd.txt` | https://www.planalto.gov.br/ccivil_03/_ato2023-2026/2026/decreto/d12881.htm |
| `lai-lei-12527-2011.txt` | https://www.planalto.gov.br/ccivil_03/_ato2011-2014/2011/lei/l12527.htm |
| `lei-9986-2000-agencias-reguladoras-pessoal.txt` | https://www.planalto.gov.br/ccivil_03/leis/l9986.htm |
| `lei-13874-2019-liberdade-economica.txt` | https://www.planalto.gov.br/ccivil_03/_ato2019-2022/2019/lei/l13874.htm |
| `lindb-decreto-lei-4657-1942.txt` | https://www.planalto.gov.br/ccivil_03/decreto-lei/del4657compilado.htm |
| `lei-12813-2013-conflito-de-interesses.txt` | https://www.planalto.gov.br/ccivil_03/_ato2011-2014/2013/lei/l12813.htm |
| `decreto-1171-1994-etica.txt` | https://www.planalto.gov.br/ccivil_03/decreto/d1171.htm |
| `lei-9784-1999-processo-administrativo.txt` | https://www.planalto.gov.br/ccivil_03/leis/l9784.htm |
| `lei-8112-1990-arts-116-142-deveres-e-responsabilidades.txt` | https://www.planalto.gov.br/ccivil_03/leis/l8112cons.htm |
| `resolucao-cd-anpd-1-2021-fiscalizacao.txt` | https://www.gov.br/anpd/pt-br/acesso-a-informacao/institucional/atos-normativos/regulamentacoes_anpd/resolucao-cd-anpd-no1-2021 |
| `resolucao-cd-anpd-2-2022-pequeno-porte.txt` | https://www.gov.br/anpd/pt-br/acesso-a-informacao/institucional/atos-normativos/regulamentacoes_anpd/resolucao-cd-anpd-no-2-de-27-de-janeiro-de-2022 |
| `resolucao-cd-anpd-4-2023-dosimetria.txt` | https://www.normasbrasil.com.br/norma/resolucao-4-2023_442688.html (republicação do DOU de 27/02/2023) |
| `resolucao-cd-anpd-15-2024-incidente-de-seguranca.txt` | https://www.normasbrasil.com.br/norma/resolucao-15-2024_458235.html (republicação do DOU de 26/04/2024; o PDF do DOU em sintse.tse.jus.br confirma a numeração e os capítulos) |
| `resolucao-cd-anpd-18-2024-encarregado.txt` | https://sintse.tse.jus.br/documentos/2024/Jul/17/diario-oficial-da-uniao-secao-1/autoridade-nacional-de-protecao-de-dados-resolucao-no-18-de-16-de-julho-de-2024-aprova-o-regulamento (cópia do DOU de 17/07/2024, Seção 1, p. 42; PDF convertido com pdftotext) |
| `resolucao-cd-anpd-19-2024-transferencia-internacional.txt` | https://www.gov.br/anpd/pt-br/acesso-a-informacao/institucional/atos-normativos/regulamentacoes_anpd/resolucao-cd-anpd-no-19-de-23-de-agosto-de-2024 |
| `resolucao-cd-anpd-36-2026-regimento-interno.txt` | https://atlaspublico.com.br/regulacao/dou/resolucao-cd-anpd-n-36-de-17-de-dezembro-de-2026-1051540 (reprodução do DOU de 18/12/2026, Seção 1, p. 323-330; original em in.gov.br) |
| `stf-temas-987-533-marco-civil-noticias.txt` | ver topo do arquivo |

Os textos federais foram lidos pelo navegador do app. Limitações e fontes secundárias: `docs/revisao-juridica/anpd.md`.
