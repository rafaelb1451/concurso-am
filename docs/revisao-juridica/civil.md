# Revisão jurídica — grupo "civil" (questões novas e ativas, índice ≥ 13399)

Data: 21 e 22/12/2026. Arquivos: `backend/revisoes/rev-jur-civil-01.json` (34 correções), `rev-jur-civil-02.json` (30),
`rev-jur-civil-03.json` (11) e `backend/revisoes/desativar-jur-civil.json` (41 desativações propostas). Gabarito e ordem das
alternativas não mudaram. `seed-extra.json` e `desativar.json` não foram editados.

## Atenção, coordenador

- **`desativar-jur-civil.json` não é lido pelo `tools/revisoes.mjs`.** Na `main` local de 22/12 faltam só os ids
  **e18131, e19290 e e27669** em `desativar.json`.
- Falta juntar também o que veio depois do commit 1735515: correções de e23705, e30512 e e28320.
- Rodar `node tools/revisoes.mjs montar` depois de juntar (`seed-revisoes.json` é gerado e pode dar conflito).

## Como foi conferido

Duas passadas sobre as 3408 questões novas e ativas (depois, a terceira, no fim deste relatório, leu por inteiro
as que aqui tiveram leitura abreviada e continuavam ativas):

1. **1470** (as que citam número, artigo, súmula ou lei): enunciado, alternativas e explicação.
2. **As outras 1938:** enunciado e correta na primeira passada; na segunda, as alternativas erradas, para achar
   segunda correta, distrator sem sentido e dispositivo errado. A leitura foi **abreviada** (fim do enunciado,
   começo da correta e cerca de 55 caracteres de cada distrator) e **sem as explicações**. Erro no meio ou no fim de
   um texto longo pode ter passado.

| Matéria | Novas ativas | Com explicação | Alternativas em leitura abreviada |
|---|---|---|---|
| Agrário | 504 | 271 | 233 |
| Bancário | 462 | 155 | 307 |
| Coletivo (Trabalho) | 507 | 419 | 88 |
| Internacional | 506 | 0 | 506 |
| Direitos Coletivos | 509 | 244 | 265 |
| Consumidor | 280 | 60 | 220 |
| Ambiental | 280 | 60 | 220 |
| Empresarial | 280 | 181 | 99 |
| Civil | 80 | 80 | 0 |
| **Total** | **3408** | **1470** | **1938** |

Processo Civil e Processo do Trabalho: **0 questões novas**.

**Conferido na fonte oficial (Planalto):** CF (arts. 7º, XXX; 20; 91; 184; 188; 189; 225; 243), EC 131/2023,
CLT (arts. 165, 522, 543, 611 a 623, 868, 895), Leis 4.504, 6.634, 7.347, 7.357 (arts. 59 e 61), 7.783,
8.629 (art. 18), 9.514 (art. 27), 11.101 (art. 163), 11.947 e 15.226, 13.189, 13.709 (art. 22), 15.040,
LC 76, DL 911, Decreto 59.566 e CC (arts. 897, 903, 1.158, 1.160, 2.038 e revogação do seguro).

**Conferido só por busca na web (fontes secundárias, sites do STJ/TST não abriram):** Súmulas 565 e 608 do
STJ, Tema 958, Súmulas 339 e 369 e OJ 365 do TST, ADI 4.296 do STF.

**Só lido (memória do revisor, sem abrir a fonte):** todo o restante, inclusive a maioria dos dispositivos
citados nas questões que não apresentaram suspeita, tratados internacionais, resoluções do CMN/BCB, CDC,
Código Florestal, SNUC, Lei 9.605, Lei das S.A. e os demais temas e súmulas. "Sem erro encontrado" não é
o mesmo que "conferido na fonte".

## Desativações da primeira passada (21)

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
| e23656 | A correta dá estabilidade a membros do conselho fiscal (OJ 365 do TST diz o contrário). |
| e18120 | Enunciado dá estabilidade ao conselho fiscal (OJ 365). |
| e21467 | Lei 9.514, art. 27, § 2º-B: a preferência vai até o segundo leilão, não até o auto de arrematação. |
| e18098 | Duas respostas defensáveis sobre aval parcial (CC, art. 897, par. único). |
| e27709 | Quórum da recuperação extrajudicial é mais da metade (Lei 11.101, art. 163), não três quintos. |
| e29616 | DL 911, art. 2º, § 2º: mora se comprova por carta com AR (Lei 13.043/2014). |
| e27630 | CC, art. 1.160: designar o objeto na denominação da S.A. é facultativo. |
| e30545 | ADI 4.296: inconstitucional a audiência prévia do art. 22, § 2º, da Lei 12.016. |

## Correções (34; * = muda também o texto de uma alternativa)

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
| e23676 | Nulidade atribuída ao art. 622 | CLT, art. 619 |
| e23684 | Recurso ordinário no inciso I | CLT, art. 895, II |
| e23685 | Greve sem sindicato: art. 3º | Lei 7.783, art. 4º, § 2º |
| e13741 | Citava a Súmula 472/STJ (comissão de permanência) | Lei 7.347, art. 18 |
| e18357 | Inciso errado do art. 1º da LACP | Lei 7.347, art. 1º, IV |
| e29404 | Fundamento em súmula cancelada (469) | Súmula 608/STJ |
| e22525 | Cita artigos do CC revogados (seguro) | Lei 15.040, art. 89 |
| e22526 | Idem | Lei 15.040, art. 94 |
| e22551 | Idem | Lei 15.040, art. 116 |
| e27669 | Idem | Lei 15.040, arts. 37 e 56 |

A revisão só troca `explicacao` e `alt`: o campo `fundamento` e o enunciado continuam como estavam.

## Segunda passada

**15 desativações novas:**

| ids | Motivo |
|---|---|
| e22550 | Lei 9.514, art. 27, § 5º-A (Lei 14.711/2023): o devedor segue obrigado pelo saldo; a correta dizia o contrário. |
| e18109, e18117, e18126, e18129, e18360, e18362, e18365, e18389, e19278, e18115, e18146, e18152, e18384, e19502 | Enunciado invertido ("sem que isso autorize", "não sendo requisito" etc.) em que duas ou mais alternativas completam a frase corretamente. |

**`rev-jur-civil-02.json` (30):** e23884 (usucapião coletiva pela redação da Lei 13.465/2017, Lei 10.257, art. 10,
conferido no Planalto); as demais trocam um distrator que repetia outro (versão curta e longa do mesmo texto) em
questões de Coletivo e Direitos Coletivos das ondas 18xxx. O texto novo é deliberadamente falso; não foi
conferido em fonte.

## Terceira passada (texto inteiro)

As questões ativas que só tinham leitura abreviada foram lidas com enunciado, alternativas e explicação inteiros,
matéria por matéria (Internacional, Bancário, Direitos Coletivos, Agrário, Consumidor, Ambiental, Empresarial,
Direito Coletivo e Civil). Agrário e Consumidor não tiveram achado novo.

**5 desativações novas** (no total, 41):

| id | Motivo |
|---|---|
| e14681 | Duas corretas: a sucessão de imóveis situados no Brasil também segue a lei do domicílio do falecido (LINDB, art. 10). |
| e20372 | O enunciado se baseia na Lei 7.102/1983, revogada pela Lei 14.967/2024 (art. 70). |
| e27669 | O enunciado diz "Segundo o Código Civil" sobre seguro; os arts. 757 a 802 foram revogados pela Lei 15.040/2024. A correção de explicação da primeira passada não bastava. |
| e18131, e19290 | O enunciado diz que a PLR não pode ser paga em periodicidade inferior a um semestre; a Lei 10.101, art. 3º, § 2º (Lei 12.832/2013), fala em trimestre civil. |

**`rev-jur-civil-03.json` (11):**

| id | Correção |
|---|---|
| e23804 | Explicação: UNCLOS, art. 252. |
| e22557 | Correta reescrita; Lei 13.506/2017, art. 30. |
| e16947 | CC, art. 1.361. |
| e23853 | Lei 10.741/2003, art. 15, § 3º. |
| e23854 | Lei 9.656, art. 10, §§ 12 e 13; ADI 7.265. |
| e27600 | Vinculação atual da ANA (Lei 9.984/2000, art. 3º). |
| e30081 | Seguro-defeso não é pago pela Previdência (Lei 10.779/2003). |
| e30120 | Retirado trecho sem amparo sobre recuperação da área. |
| e23705 | A correta revertia honorários ao sindicato; o art. 16 da Lei 5.584 foi revogado (Lei 13.725/2018). O campo `fundamento` ainda cita o art. 16. |
| e30512 | Explicação negava a compensação dos dias de greve; o Tema 531 a permite havendo acordo. |
| e28320 | Acrescentado o CC, art. 1.815-A (Lei 14.661/2023). |

Conferido no Planalto nesta passada: CLT (art. 791-A, § 1º) e Leis 5.584 (arts. 14 a 18), 9.984 (art. 3º), 10.101 (art. 3º, § 2º),
10.779 (arts. 2º e 5º), 13.506 (art. 30), 14.661 e 14.967 (art. 70). Só por busca na web: ADI 7.265 e Tema 531.

## Sem conferência (dúvidas em aberto, mantidas no ar)

- e14504: a correta fala em "viés" da Selic, instrumento em desuso.
- e14842: o fundamento cita o art. 42, § 3º, da LGPD; o dispositivo direto é o art. 22. Não corrigido porque o `montar` recusa revisar a questão (correta muito mais longa que os distratores).
- e27416: leitura da Súmula 532/STJ como dano moral presumido.
- e29404: a correta ("plano de saúde") é verdadeira com a ressalva das autogestões.
- Qualidade: nas ondas 18xxx–19xxx vários distratores são fracos ou absurdos. Os repetidos foram trocados; os
  demais não quebram o gabarito.
- Agrário: alguns distratores têm o enchimento "observada a regra geral aplicável…" (e13524, e13527, e13528,
  e13533, e13535–e13539, e13575, e13577). Não foram alterados.
