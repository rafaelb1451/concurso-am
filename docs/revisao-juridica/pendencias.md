# Revisão jurídica — fechamento das pendências (22/12/2026)

## O que mudou
- **`fundamento`** passou a ser corrigível: `backend/revisoes/fundamentos.json` (`{ "e123": "texto" }`), aplicado por
  `tools/revisoes.mjs montar` e pelo `RevisaoLoader`. 84 fundamentos corrigidos, entre eles os seis do Decreto 11.747.
- **Distratores com enchimento** reescritos nas 83 ativas das faixas e14293–e14300, e15501–e15550 e e18981–e19005.
- **Pontuais** (`rev-jur-z-pendencias-01.json`): e14346, e14504, e14651, e14749, e14842, e15735, e15897, e19954,
  e20291, e20622, e22651, e23116, e23718, e27416, e27996, e29869 e e31164.
- **Enunciados** (`enunciados-manuais.json`): e14651, e14749, e15409, e15897, e20291, e22059, e23116, e27218, e29711,
  e30801, e30934 e e31164. O enunciado *pode* ser corrigido por aqui, ao contrário do que dizem os relatórios anteriores.
- Nenhuma desativação nova: os ids dos três `desativar-jur-*.json` já estavam em `desativar.json`.
- A varredura por normas superadas foi feita por expressões sobre enunciado, alternativas, explicação e fundamento
  das ativas novas. Ela não substitui releitura: regra descrita com outras palavras pode ter passado.

## Fontes abertas nesta rodada
Planalto: Decreto 11.016/2022; CF, arts. 100, § 5º, e 166-A; CPM, art. 151; CPPM, arts. 538 a 549; Leis 12.212/2010 e
14.237/2021. Regimento Interno do STM, art. 127. Resolução CONTRAN 969/2022 (revoga a 231/2007); o quadro de cores da Resolução 241/2007 veio de site não oficial (normasbrasil). Súmula 532
do STJ: só pelo resultado de busca na web. Os demais fundamentos vieram dos relatórios anteriores.

## Ficou de fora
- **Enchimento em outras matérias:** uma busca pelas mesmas frases ainda encontra cerca de 400 questões ativas
  (índice ≥ 13399), sobretudo Ética Profissional, Direitos Coletivos, Direito Coletivo, Assistencial, Processo Penal
  Militar, Medicina Legal e Agrário. É defeito de redação (entrega a resposta), não de gabarito.

## Conferência dos 84 fundamentos (22/12/2026)
Os 84 foram comparados com o texto da norma antes da publicação; nenhum precisou mudar. Duas explicações foram corrigidas:
e13529 (saiu a frase sobre renovar o decreto após um ano, não confirmada) e e22857 (citava o inciso III em vez do IV).
Sem fonte oficial aberta: quadro de cores de placas (e23116), Portaria Interministerial 18/2007 (e20284, só fontes secundárias)
e PNAS/NOB-SUAS (e20279 e e18010).
