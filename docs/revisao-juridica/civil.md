# Revisão jurídica — grupo "civil" (questões novas e ativas, índice ≥ 13399)

Data: 21/12/2026. Arquivos: `backend/revisoes/rev-jur-civil-01.json` (31 correções) e
`backend/revisoes/desativar-jur-civil.json` (13 desativações propostas). Gabarito e ordem das
alternativas não mudaram. `seed-extra.json` e `desativar.json` não foram editados.

## Atenção, coordenador

- **`desativar-jur-civil.json` não é lido pelo `tools/revisoes.mjs`.** Os 13 ids precisam ser fundidos em
  `backend/revisoes/desativar.json`; até lá continuam no ar.
- Rodar `node tools/revisoes.mjs montar` de novo depois de fundir os grupos (`seed-revisoes.json` é
  gerado e deve dar conflito).

## Como foi conferido (limites)

A conferência foi feita **de memória jurídica do revisor**, sem cotejar o texto em fonte oficial
(Planalto/STF/STJ/TST). As consultas externas foram duas: uma busca web sobre o percentual do PNAE
(Lei 15.226/2025) e o texto da [EC 131/2023 no Planalto](https://planalto.gov.br/ccivil_03/constituicao/emendas/emc/emc131.htm), que confirma as quatro desativações de nacionalidade. "Sem erro encontrado" não é o mesmo que "conferido na fonte". Antes de tratar como
definitivo, vale checar em fonte oficial principalmente as desativações por norma que mudou.

| Matéria | Novas ativas | Lidas com alternativas e explicação¹ | Lidas só enunciado + correta¹ | Só varredura automática² |
|---|---|---|---|---|
| Agrário | 504 | 271 | 0 | 233 |
| Bancário | 462 | 155 | 0 | 307 |
| Coletivo (Trabalho) | 507 | 419 | 0 | 88 |
| Internacional | 506 | 0 | 269 | 237 |
| Direitos Coletivos | 509 | 244 | 162 | 103 |
| Consumidor | 280 | 60 | 121 | 99 |
| Ambiental | 280 | 60 | 38 | 182 |
| Empresarial | 280 | 181 | 0 | 99 |
| Civil | 80 | 80 | 0 | 0 |
| **Total** | **3408** | **1470** | **590** | **1348** |

Processo Civil e Processo do Trabalho: **0 questões novas** (confirmado no `seed-extra.json`).

¹ Priorizadas as que citam número, artigo, prazo, súmula, tema ou lei; texto longo foi lido truncado.
Na leitura reduzida não houve checagem de "duas corretas" entre os distratores.
² Busca por termos (EIRELI, leis revogadas, súmulas canceladas, perda de nacionalidade), alternativas
repetidas e correta contida em distrator. **Não é revisão.**

## Desativações propostas (13)

| id | Motivo |
|---|---|
| e18137 | Alternativas A e B descrevem a mesma conduta vedada (Lei 7.783/1989, art. 7º, par. único). |
| e18139 | Todas as alternativas servem ao "não autoriza"; lógica quebrada. |
| e18143 | Enunciado inacabado; três alternativas completam a frase. |
| e18147 | Alternativas B e D dizem o mesmo: duas corretas. |
| e16834 | PNAE: a correta (30%) foi superada por 45% (Lei 15.226/2025, art. 14 da Lei 11.947/2009). |
| e21440 | Atribui à Súmula 565/STJ o conteúdo do Tema 958. |
| e20382 | Atribui ao art. 619 da CLT a regra do art. 623. |
| e20383 | Atribui ao art. 620 da CLT a regra do art. 611-A. |
| e20389 | Erra o nome e a vigência do Programa Seguro-Emprego. |
| e14675 | EC 131/2023: perda de nacionalidade (art. 12, § 4º) mudou. |
| e15934 | Idem: adquirir outra nacionalidade já não gera perda. |
| e17114 | Idem. |
| e19360 | Idem (premissa das exceções antigas). |

## Correções (31; * = muda também o texto de uma alternativa)

| id | Erro corrigido | Base |
|---|---|---|
| e18133 | Prazos de aviso de greve sem os dispositivos certos | Lei 7.783, arts. 3º, par. único, e 13 |
| e13529 | Prazo de 2 anos atribuído à CF | LC 76/1993, art. 3º |
| e13534 | Indisponibilidade de terras atribuída ao art. 188 | CF, art. 225, § 5º |
| e14416* | Faixa de fronteira tratada como bem da União | CF, art. 20, § 2º |
| e14440* | Vedação de laudêmio ampla demais | CC, art. 2.038, § 1º, I |
| e14443* | Destinação da expropriação desatualizada | CF, art. 243 (EC 81/2014) |
| e16817 | Prazo da ação de desapropriação | LC 76, art. 3º |
| e16826 | Órgão do assentimento na fronteira | Lei 6.634/1979; CF, art. 91, § 1º, III |
| e17973 | Inegociabilidade do título: artigo errado | Lei 8.629, art. 18, § 1º |
| e17978 | 15% do arrendamento: artigo errado | Lei 4.504, art. 95, XII |
| e22440* | Faixa de fronteira como bem da União | CF, art. 20, § 2º |
| e22443* | Prazo de arrendamento incompleto | Decreto 59.566, art. 13 |
| e22436 | Fundamento das terras devolutas | CF, arts. 225, § 5º, e 188 |
| e23484 | Prazo de 2 anos atribuído ao art. 184, § 2º | LC 76, art. 3º |
| e23505 | 15%: artigo errado | Lei 4.504, art. 95, XII |
| e30354 | Prazos mínimos do arrendamento | Decreto 59.566, art. 13 |
| e23618 | Locupletamento atribuído ao art. 59 | Lei 7.357, art. 61 |
| e14589 | Vigência da sentença normativa: art. 867 | CLT, art. 868, par. único |
| e18126 | Extensão a categorias inorganizadas: art. errado | CLT, arts. 611, § 2º, e 617 |
| e18124 | Garantia da CIPA atribuída ao art. 165 | ADCT, art. 10, II, a |
| e20381 | Art. 617 no lugar do 611, § 2º | CLT |
| e20378* | Alternativa correta acrescentava exceção inexistente | CLT, art. 614, § 1º |
| e22595 | Inciso errado do art. 611-B | CF, art. 7º, XXX |
| e22609 | Amamentação no inciso XIII | CLT, art. 611-B, XXX |
| e23656 | Súmula 369, item I | Súmula 369, II, TST |
| e23676 | Nulidade atribuída ao art. 622 | CLT, art. 619 |
| e23684 | Recurso ordinário no inciso I | CLT, art. 895, II |
| e23685 | Greve sem sindicato: art. 3º | Lei 7.783, art. 4º, § 2º |
| e13741 | Citava a Súmula 472/STJ (comissão de permanência) | Lei 7.347, art. 18 |
| e18357 | Inciso errado do art. 1º da LACP | Lei 7.347, art. 1º, IV |
| e29404 | Fundamento em súmula cancelada (469) | Súmula 608/STJ |

A revisão só troca `explicacao` e `alt`: o campo `fundamento` e o enunciado continuam como estavam.

## Sem conferência (dúvidas em aberto, mantidas no ar)

- e14842: o fundamento cita o art. 42, § 3º, da LGPD; o dispositivo direto é o art. 22. Não corrigido porque o `montar` recusa revisar a questão (correta muito mais longa que os distratores).
- e27416: leitura da Súmula 532/STJ como dano moral presumido.
- e20376: quórum do art. 612 da CLT após a reforma.
- e21467: marco final da preferência do devedor fiduciante (Lei 9.514, art. 27, § 2º-B, após a Lei 14.711/2023).
- e30356: prazo da preferência do arrendatário.
- e29404: a correta ("plano de saúde") é verdadeira com a ressalva das autogestões.
- Qualidade: várias questões das ondas 18xxx–19xxx têm distratores repetidos ou quase iguais e enunciados
  em frase inacabada (ex.: e18109, e18111, e18112, e18146, e18370, e19274, e19278). Não quebram o gabarito
  de forma evidente, mas merecem revisão editorial.
- Agrário: alguns distratores têm o enchimento "observada a regra geral aplicável…" (e13524, e13527, e13528,
  e13533, e13535–e13539, e13575, e13577). Não foram alterados.
