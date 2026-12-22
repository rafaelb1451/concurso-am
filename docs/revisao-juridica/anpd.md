# Revisão jurídica — certame ANPD (21/12/2026)

## Revisão dos 93 itens já integrados
Conferidos item a item contra o texto de `lgpd-lei-13709-2018.txt`, `lei-13848-2019-agencias-reguladoras.txt`,
`lei-15352-2026-carreira-anpd.txt` e `eca-digital-lei-15211-2025.txt`. Nenhum erro de gabarito ou de fundamento.
Única correção: `e31357` (`backend/revisoes/rev-anpd-01.json`) — a explicação passou a informar que o Decreto
12.881/2026 já aprovou a nova estrutura da ANPD. O gabarito (Certo, como regra da Lei 15.352/2026) não mudou.
Não houve item a desativar.

## Lotes novos
471 itens C/E em `backend/lotes/lote-anpd-*.json` (geradores em `backend/lotes/fontes/anpd/`), 244 certos.
Matérias: ECA Digital (95), Marco Civil e decretos (67), Resoluções da ANPD (142), estrutura, dirigentes,
LINDB e liberdade econômica (79), LAI (42), ética e conflito de interesses (46).
**Ainda não anexados** ao `seed-extra.json` (quem anexa é a sessão coordenadora, que também mapeia o certame).

## Normas obtidas
Lista com URL e data em `docs/legislacao/README.md`.

## Fontes secundárias e incertezas
- **STF, Temas 987 e 533:** só as notícias oficiais do STF; a redação integral da tese (inclusive a ajustada nos
  embargos de 17/06/2026) não foi obtida. Itens sobre o tema seguem as notícias e o Decreto 12.975/2026.
- **Resoluções CD/ANPD 4/2023 e 15/2024:** texto de agregador (normasbrasil), não do DOU. A 18/2024 é cópia do DOU
  hospedada no TSE; a 36/2026 é reprodução do DOU em site de terceiro. Conferir no DOU quando possível.
- **Redação oficial:** o resumo em `materiais.json` usa o Manual de Redação da Presidência, que **não** foi salvo
  em `docs/legislacao/`. Não há questões sobre redação oficial.
- **Não baixados:** Decretos 7.724/2012 e 7.845/2012 (LAI), Lei 8.429/1992. Nada foi escrito sobre eles.
- Os dispositivos do Marco Civil vindos da MP 1.068 (rejeitada) não foram usados.
- A dificuldade (1–3) não teve segunda avaliação.

## Segunda leitura dos 471 itens novos (21/12/2026)
Gabarito e artigo do fundamento relidos contra os textos salvos, pela mesma sessão que os escreveu (não é revisão
de outra pessoa). Nenhum gabarito errado. 2 itens mudaram, só no fundamento: `eca-digital-02` índice 2 (o Centro de
Triagem é autorizado pelo art. 1º, II, do Decreto 12.880, não pelo art. 3º sozinho) e `etica-01` índice 30
(art. 142, I a III, da Lei 8.112). Antes disso, um item de `eca-digital-01` voltou a Certo para eliminar um enunciado
repetido. Há pares de itens quase iguais (ex.: `eca-digital-01` 19/20, 41/42 e 50/51), mantidos.
