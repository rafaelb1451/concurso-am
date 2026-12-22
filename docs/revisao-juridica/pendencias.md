# Revisão jurídica — fechamento das pendências (22/12/2026)

## O que mudou
- **`fundamento`** passou a ser corrigível: `backend/revisoes/fundamentos.json` (`{ "e123": "texto" }`), aplicado por
  `tools/revisoes.mjs montar` e pelo `RevisaoLoader`. 78 fundamentos corrigidos (os seis do Decreto 11.747, conferidos
  no Decreto 11.016/2022, e os apontados nos relatórios ou que ficaram citando norma revogada depois da explicação).
- **Distratores com enchimento** reescritos nas 83 ativas das faixas e14293–e14300, e15501–e15550 e e18981–e19005.
- **Pontuais** (`rev-jur-z-pendencias-01.json`): e14346, e19954, e14504, e14749, e14842, e22651, e23718, e27996,
  e29869 e e31164.
- **Enunciados** (`enunciados-manuais.json`): e14749, e22059, e27218, e29711, e30801 e e31164. O enunciado *pode*
  ser corrigido por aqui, ao contrário do que dizem os relatórios anteriores.
- Nenhuma desativação nova: os ids dos três `desativar-jur-*.json` já estavam em `desativar.json`.
- A varredura por normas superadas foi feita por expressões sobre enunciado, alternativas, explicação e fundamento
  das ativas novas. Ela não substitui releitura: regra descrita com outras palavras pode ter passado.

## Ficou de fora
- **Enchimento em outras matérias:** uma busca pelas mesmas frases ainda encontra cerca de 400 questões ativas
  (índice ≥ 13399), sobretudo Ética Profissional, Direitos Coletivos, Direito Coletivo, Assistencial, Processo Penal
  Militar, Medicina Legal e Agrário. É defeito de redação (entrega a resposta), não de gabarito.
- e20622, e23116, e27416 e e15409: dúvidas de redação ou de doutrina, mantidas no ar.
