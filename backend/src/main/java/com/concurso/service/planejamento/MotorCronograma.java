package com.concurso.service.planejamento;

import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Aloca blocos de estudo e revisoes na grade do aluno. Classe pura (sem Spring, sem banco):
 * recebe o retrato do plano e devolve os dias, o que permite testar o algoritmo isoladamente.
 *
 * <p>Regras:</p>
 * <ol>
 *   <li>As revisoes vencidas entram primeiro, limitadas a 40% do tempo do dia (o resto fica para o
 *       dia seguinte), 15 minutos cada.</li>
 *   <li>O tempo restante vira blocos do tamanho escolhido. Cada bloco e' um topico pendente: 60%
 *       de teoria e 40% de questoes (cerca de 3 minutos por questao).</li>
 *   <li>A materia de cada bloco sai de um {@link SeletorMateria}: no cronograma semanal, rodizio
 *       ponderado por peso da materia e dificuldade declarada; no ciclo, a sequencia fixa do ciclo,
 *       que avanca independentemente do dia da semana.</li>
 *   <li>Cada topico planejado gera, na simulacao, revisoes em 1, 7 e 30 dias — o cronograma futuro
 *       ja mostra a carga de revisao que o estudo de hoje vai criar.</li>
 * </ol>
 */
public final class MotorCronograma {

    public static final int[] ETAPAS_REVISAO = {1, 7, 30};
    public static final int MINUTOS_REVISAO = 15;
    static final int BLOCO_MINIMO = 25;
    static final double FATIA_MAXIMA_REVISAO = 0.4;
    static final int MINUTOS_POR_QUESTAO = 3;

    public enum Tipo { TEORIA, QUESTOES, REVISAO }

    public record TopicoPendente(String chave, String materia, String nome, String assunto, int questoes) {
    }

    /** {@code id} nulo = revisao simulada (ainda nao existe no banco). */
    public record RevisaoPendente(Long id, String chave, String materia, String nome, String assunto, int etapa,
                                  LocalDate devidaEm) {
    }

    public record Tarefa(Tipo tipo, String materia, String chave, String assunto, String titulo, int minutos, int questoes,
                         Long revisaoId, int etapa) {
    }

    public record Dia(LocalDate data, int minutosDisponiveis, List<Tarefa> tarefas) {
        public int minutosPlanejados() {
            return tarefas.stream().mapToInt(Tarefa::minutos).sum();
        }
    }

    /**
     * @param minutosSemana   minutos de segunda (0) a domingo (6)
     * @param pendentes       topicos ainda nao estudados, na ordem do edital
     * @param minutosJaFeitos minutos ja cumpridos hoje (descontados do primeiro dia)
     * @param ultimaMateria   materia do ultimo bloco feito hoje (evita repetir em seguida)
     */
    public record Entrada(int[] minutosSemana, int blocoMinutos, List<TopicoPendente> pendentes,
                          List<RevisaoPendente> revisoes, LocalDate inicio, int dias,
                          int minutosJaFeitos, String ultimaMateria) {
        public Entrada {
            Objects.requireNonNull(minutosSemana);
            if (minutosSemana.length != 7) {
                throw new IllegalArgumentException("minutosSemana precisa de 7 posicoes");
            }
            if (dias < 1 || dias > 120) {
                throw new IllegalArgumentException("dias fora do intervalo 1..120");
            }
        }
    }

    /** Escolhe a materia do proximo bloco entre as que ainda tem topico pendente. */
    public interface SeletorMateria {
        String proxima(List<String> disponiveis, String anterior);
    }

    private MotorCronograma() {
    }

    public static List<Dia> gerar(Entrada entrada, SeletorMateria seletor) {
        Map<String, Deque<TopicoPendente>> filas = new LinkedHashMap<>();
        for (TopicoPendente t : entrada.pendentes()) {
            filas.computeIfAbsent(t.materia(), m -> new ArrayDeque<>()).add(t);
        }
        List<RevisaoPendente> revisoes = new ArrayList<>(entrada.revisoes());
        revisoes.sort(Comparator.comparing(RevisaoPendente::devidaEm));

        int bloco = Math.max(BLOCO_MINIMO, entrada.blocoMinutos());
        String anterior = entrada.ultimaMateria();
        List<Dia> dias = new ArrayList<>();
        for (int i = 0; i < entrada.dias(); i++) {
            LocalDate data = entrada.inicio().plusDays(i);
            int disponivel = entrada.minutosSemana()[data.getDayOfWeek().getValue() - 1];
            int restante = i == 0 ? Math.max(0, disponivel - entrada.minutosJaFeitos()) : disponivel;
            List<Tarefa> tarefas = new ArrayList<>();

            // 1. revisoes vencidas, ate 40% do dia (minimo uma se couber)
            int tetoRevisao = Math.max(MINUTOS_REVISAO, (int) Math.floor(restante * FATIA_MAXIMA_REVISAO));
            int usadoRevisao = 0;
            var it = revisoes.iterator();
            while (it.hasNext() && restante >= MINUTOS_REVISAO && usadoRevisao + MINUTOS_REVISAO <= tetoRevisao) {
                RevisaoPendente r = it.next();
                if (r.devidaEm().isAfter(data)) {
                    break;
                }
                tarefas.add(new Tarefa(Tipo.REVISAO, r.materia(), r.chave(), r.assunto(),
                        "Revisão " + rotuloEtapa(r.etapa()) + ": " + r.nome(), MINUTOS_REVISAO, 0, r.id(), r.etapa()));
                it.remove();
                usadoRevisao += MINUTOS_REVISAO;
                restante -= MINUTOS_REVISAO;
            }

            // 2. blocos de topico
            List<RevisaoPendente> novas = new ArrayList<>();
            while (restante >= BLOCO_MINIMO) {
                int tamanho = Math.min(bloco, restante);
                if (restante - tamanho > 0 && restante - tamanho < BLOCO_MINIMO) {
                    tamanho = restante; // absorve a sobra pequena no ultimo bloco
                }
                List<String> disponiveis = filas.entrySet().stream()
                        .filter(e -> !e.getValue().isEmpty()).map(Map.Entry::getKey).toList();
                if (disponiveis.isEmpty()) {
                    tarefas.add(new Tarefa(Tipo.QUESTOES, null, null, null, "Questões mistas de todo o edital",
                            tamanho, Math.max(5, tamanho / MINUTOS_POR_QUESTAO), null, 0));
                    restante -= tamanho;
                    continue;
                }
                String materia = seletor.proxima(disponiveis, anterior);
                anterior = materia;
                TopicoPendente topico = filas.get(materia).poll();
                int minutosQuestoes = topico.questoes() <= 0 ? 0 : (int) Math.round(tamanho * 0.4);
                int quantidade = Math.min(topico.questoes(),
                        Math.max(5, Math.min(30, minutosQuestoes / MINUTOS_POR_QUESTAO)));
                if (quantidade <= 0) {
                    minutosQuestoes = 0;
                }
                tarefas.add(new Tarefa(Tipo.TEORIA, materia, topico.chave(), topico.assunto(), topico.nome(),
                        tamanho - minutosQuestoes, 0, null, 0));
                if (minutosQuestoes > 0) {
                    tarefas.add(new Tarefa(Tipo.QUESTOES, materia, topico.chave(), topico.assunto(),
                            quantidade + " questões: " + topico.nome(), minutosQuestoes, quantidade, null, 0));
                }
                for (int etapa : ETAPAS_REVISAO) {
                    novas.add(new RevisaoPendente(null, topico.chave(), materia, topico.nome(), topico.assunto(), etapa,
                            data.plusDays(etapa)));
                }
                restante -= tamanho;
            }
            if (!novas.isEmpty()) {
                revisoes.addAll(novas);
                revisoes.sort(Comparator.comparing(RevisaoPendente::devidaEm));
            }
            dias.add(new Dia(data, disponivel, List.copyOf(tarefas)));
        }
        return dias;
    }

    static String rotuloEtapa(int etapa) {
        return switch (etapa) {
            case 1 -> "de 24 h";
            case 7 -> "de 7 dias";
            case 30 -> "de 30 dias";
            default -> "de " + etapa + " dias";
        };
    }

    /** Fator da dificuldade declarada: materia dificil recebe o dobro do tempo da facil. */
    public static double fatorDificuldade(int dificuldade) {
        return switch (dificuldade) {
            case 1 -> 0.75;
            case 3 -> 1.5;
            default -> 1.0;
        };
    }

    /**
     * Rodizio ponderado suave (smooth weighted round-robin): cada materia acumula seu peso a cada
     * escolha e a maior pontuacao vence; a vencedora perde a soma dos pesos. Distribui na proporcao
     * dos pesos sem agrupar a mesma materia em sequencia. So' repete a anterior quando nenhuma outra esta em dia.
     */
    public static final class RodizioPonderado implements SeletorMateria {
        private final Map<String, Double> pesos;
        private final Map<String, Double> credito = new LinkedHashMap<>();

        public RodizioPonderado(Map<String, Double> pesos) {
            this.pesos = pesos;
        }

        @Override
        public String proxima(List<String> disponiveis, String anterior) {
            double soma = 0;
            for (String m : disponiveis) {
                double p = pesos.getOrDefault(m, 1.0);
                credito.merge(m, p, Double::sum);
                soma += p;
            }
            String escolhida = null;
            for (String m : disponiveis) {
                if (escolhida == null || credito.get(m) > credito.get(escolhida)) {
                    escolhida = m;
                }
            }
            if (escolhida.equals(anterior)) {
                // repete a anterior so' se nenhuma outra materia estiver "em dia" (credito positivo)
                String alternativa = null;
                for (String m : disponiveis) {
                    if (!m.equals(anterior) && credito.get(m) > 0
                            && (alternativa == null || credito.get(m) > credito.get(alternativa))) {
                        alternativa = m;
                    }
                }
                if (alternativa != null) {
                    escolhida = alternativa;
                }
            }
            credito.merge(escolhida, -soma, Double::sum);
            return escolhida;
        }
    }

    /**
     * Ciclo de estudos: uma sequencia fixa de materias (cada uma aparece em proporcao ao peso) que
     * o aluno percorre na ordem, sem amarrar materia a dia da semana. A posicao avanca a cada bloco.
     */
    public static final class Ciclo implements SeletorMateria {
        private final List<String> sequencia;
        private int posicao;

        public Ciclo(List<String> sequencia, int posicaoInicial) {
            if (sequencia.isEmpty()) {
                throw new IllegalArgumentException("ciclo vazio");
            }
            this.sequencia = sequencia;
            this.posicao = Math.floorMod(posicaoInicial, sequencia.size());
        }

        @Override
        public String proxima(List<String> disponiveis, String anterior) {
            for (int i = 0; i < sequencia.size(); i++) {
                String m = sequencia.get(Math.floorMod(posicao + i, sequencia.size()));
                if (disponiveis.contains(m)) {
                    posicao = Math.floorMod(posicao + i + 1, sequencia.size());
                    return m;
                }
            }
            return disponiveis.get(0);
        }

        /** Monta a sequencia: cada materia ocupa de 1 a 4 blocos por volta, intercalados. */
        public static List<String> montar(Map<String, Double> pesos) {
            double menor = pesos.values().stream().mapToDouble(Double::doubleValue).min().orElse(1.0);
            Map<String, Integer> blocos = new LinkedHashMap<>();
            int total = 0;
            for (var e : pesos.entrySet()) {
                int n = (int) Math.max(1, Math.min(4, Math.round(e.getValue() / menor)));
                blocos.put(e.getKey(), n);
                total += n;
            }
            RodizioPonderado rodizio = new RodizioPonderado(pesos);
            Map<String, Integer> restam = new LinkedHashMap<>(blocos);
            List<String> sequencia = new ArrayList<>();
            String anterior = null;
            for (int i = 0; i < total; i++) {
                List<String> abertas = restam.entrySet().stream().filter(e -> e.getValue() > 0)
                        .map(Map.Entry::getKey).toList();
                String m = rodizio.proxima(abertas, anterior);
                restam.merge(m, -1, Integer::sum);
                sequencia.add(m);
                anterior = m;
            }
            return sequencia;
        }
    }
}
