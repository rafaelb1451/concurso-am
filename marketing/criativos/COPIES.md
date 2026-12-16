# Criativos QB Concurso — copies para anúncio

PNGs prontos em `png/`. Para editar um texto, mude o `.html` e regere (comando no fim).

| Peça | Formato | Ângulo | Uso sugerido |
|---|---|---|---|
| `01-hero-feed` | 1080×1350 (4:5) | Marca + números | Topo de funil, público amplo |
| `02-questao-feed` | 1080×1350 (4:5) | "Você acertaria esta?" | Engajamento / tráfego (melhor gancho) |
| `03-tutor-feed` | 1080×1080 (1:1) | Tutor de IA (Plano Plus) | Remarketing de quem já praticou |
| `04-gratis-story` | 1080×1920 (9:16) | 10 questões grátis | Stories/Reels — conversão para a prática grátis |
| `05-preco-feed` | 1080×1080 (1:1) | R$ 29,90/mês ilimitado | Fundo de funil / remarketing |
| `06-certames-story` | 1080×1920 (9:16) | PM-AM × PC-AM | Segmentação por interesse no concurso |
| `07-crea-feed` | 1080×1350 (4:5) | Legislação do CREA-AM + questão de ART | Público do concurso CREA-AM (engenharia, agronomia, área técnica) |

Stories deixam ~220 px livres em cima e ~260 px embaixo (zona da interface do Instagram).

## 08–21 — Perguntas para stories (1080×1920)
Sete questões autorais (estilo FGV), cada uma em dois stories: pergunta (nº par) e gabarito com fundamento (nº ímpar). Poste a pergunta, use o adesivo de enquete/caixa de perguntas do Instagram por cima e, algumas horas depois, o gabarito.
Constitucional (08/09), Penal (10/11), Art. 37 CF (12/13), Processo Penal (14/15), Português (16/17), RLM (18/19), Art. 144 CF (20/21).
**CTA:** Fazer 10 grátis → qbconcurso.com.br
Os HTMLs foram gerados por script; para trocar a questão, edite o `.html` e regere o PNG como descrito abaixo.

---

## 01 — Hero
**Texto principal:** A banca é FGV. O treino também tem que ser. Quase 5 mil questões comentadas para Soldado PM-AM e Investigador PC-AM, todas com o artigo de lei que resolve. Comece com 10 questões grátis, sem cadastro.
**Título:** Quebre a banca FGV antes da prova
**Descrição:** 10 questões grátis, sem cartão
**CTA:** Saiba mais

## 02 — Você acertaria esta?
**Texto principal:** A FGV adora trocar uma palavra só. Aqui, "dia" virou "noite" — e muita gente marca a letra A. No QB, cada questão vem com o fundamento literal (artigo, inciso, item do edital) para você não cair de novo.
**Título:** Você acertaria esta questão?
**Descrição:** Teste 10 questões grátis
**CTA:** Saiba mais

## 03 — Tutor
**Texto principal:** Errou e não entendeu o porquê? No Plano Plus, o tutor de IA explica a questão que está na sua tela, com base na lei, e não inventa artigo nem súmula.
**Título:** Um tutor que explica com a lei na mão
**Descrição:** PM-AM e PC-AM, estilo FGV
**CTA:** Saiba mais

## 04 — 10 grátis (stories)
**Texto principal:** Escolha a matéria e responda 10 questões no estilo FGV agora, pelo celular, sem cadastro e sem cartão. Gabarito comentado na hora.
**Título:** 10 questões grátis no estilo FGV
**CTA:** Começar agora / Saiba mais

## 05 — Preço
**Texto principal:** Questões ilimitadas para o seu concurso por R$ 29,90/mês: comentário com o artigo de lei, simulado cronometrado e evolução por matéria. Antes de assinar, faça 10 questões grátis.
**Título:** Questões ilimitadas por R$ 29,90/mês
**Descrição:** Cancele quando quiser
**CTA:** Assinar / Saiba mais

## 06 — Certames (stories)
**Texto principal:** Vai prestar Soldado PM-AM ou Investigador PC-AM? O QB separa as questões pelo seu edital, no estilo da FGV, com questões comentadas e simulado no formato da prova.
**Título:** Questões separadas pelo seu edital
**CTA:** Praticar grátis

## 07 — CREA-AM
**Texto principal:** Vai prestar o concurso do CREA-AM? A prova cobra a letra da Lei 5.194/66, da Lei 6.496/77 (ART), das resoluções do CONFEA e do Regimento Interno. No QB você tem mais de 1.000 questões no estilo ACCESS, cada uma com o artigo que resolve, e materiais de estudo da legislação do edital.
**Título:** Mais de 1.000 questões comentadas para o CREA-AM
**Descrição:** Estilo ACCESS, com o fundamento de cada resposta
**CTA:** Saiba mais

Variações de título: "ART verbal precisa de anotação? A lei responde" · "CREA-AM: estude a lei pelo artigo, não pelo resumo".

---

### Variações de título para teste A/B
- Quebre a banca antes que ela quebre você
- A FGV troca uma palavra. Você percebe?
- Treine com o artigo de lei do lado de cada questão
- Soldado PM-AM: comece hoje, grátis
- Investigador PC-AM: treine no formato FGV

### Cuidados
- Não usar "aprovação garantida" nem "questões oficiais da FGV": o banco mistura prova real e
  questões **autorais** no estilo FGV (o criativo 02 já traz o selo "autoral").
- Não usar logo ou marca da PMAM, da PCAM, do CREA-AM, do CONFEA, da FGV ou da ACCESS nas peças (risco de reprovação no Meta e de
  parecer material oficial).
- Números de produção em 02/12/2026: 4.987 questões ativas em 83 matérias (`/api/publico/materias`); o CREA-AM passa de 1.000. Atualize se o banco mudar.

### Regerar os PNGs
```bash
E="/c/Program Files (x86)/Microsoft/Edge/Application/msedge.exe"; W=$(pwd -W)
"$E" --headless=new --hide-scrollbars --window-size=1080,1350 --screenshot="$W/png/01-hero-feed.png" "file:///$W/01-hero-feed.html"
```
(1080,1080 para 03 e 05; 1080,1920 para os stories.)
