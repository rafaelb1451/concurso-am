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

Stories deixam ~220 px livres em cima e ~260 px embaixo (zona da interface do Instagram).

---

## 01 — Hero
**Texto principal:** A banca é FGV. O treino também tem que ser. 1.004 questões para Soldado PM-AM e Investigador PC-AM, todas comentadas com o artigo de lei que resolve. Comece com 10 questões grátis, sem cadastro.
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
**Texto principal:** Vai prestar Soldado PM-AM ou Investigador PC-AM? O QB separa as questões pelo seu edital, no estilo da FGV, com 602 e 739 questões comentadas.
**Título:** Questões separadas pelo seu edital
**CTA:** Praticar grátis

---

### Variações de título para teste A/B
- Quebre a banca antes que ela quebre você
- A FGV troca uma palavra. Você percebe?
- Treine com o artigo de lei do lado de cada questão
- Soldado PM-AM: comece hoje, grátis
- Investigador PC-AM: 739 questões comentadas

### Cuidados
- Não usar "aprovação garantida" nem "questões oficiais da FGV": o banco mistura prova real e
  questões **autorais** no estilo FGV (o criativo 02 já traz o selo "autoral").
- Não usar logo ou marca da PMAM, da PCAM ou da FGV nas peças (risco de reprovação no Meta e de
  parecer material oficial).
- Os números (1.004 / 602 / 739 / 524) são do banco em 02/12/2026; atualize se o banco mudar.

### Regerar os PNGs
```bash
E="/c/Program Files (x86)/Microsoft/Edge/Application/msedge.exe"; W=$(pwd -W)
"$E" --headless=new --hide-scrollbars --window-size=1080,1350 --screenshot="$W/png/01-hero-feed.png" "file:///$W/01-hero-feed.html"
```
(1080,1080 para 03 e 05; 1080,1920 para os stories.)
