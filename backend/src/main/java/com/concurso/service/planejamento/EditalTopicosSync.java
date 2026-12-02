package com.concurso.service.planejamento;

import com.concurso.domain.Edital;
import com.concurso.domain.EditalTopico;
import com.concurso.repo.EditalTopicoRepository;
import com.concurso.repo.QuestionRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Monta a arvore verticalizada do edital a partir do conteudo do certame no banco de questoes:
 * materias (ordenadas pelo volume de questoes, que espelha a cobranca da banca) e, dentro delas,
 * os assuntos. Idempotente: topico existente e' atualizado pela chave; topico que sumiu do banco
 * fica inativo (o progresso do aluno nele e' preservado).
 */
@Component
public class EditalTopicosSync {

    /** Materia com menos questoes que isso no certame e' ruido de etiquetagem, nao edital. */
    static final int MINIMO_POR_MATERIA = 10;
    /** Assunto com menos questoes que isso nao vira topico proprio. */
    static final int MINIMO_POR_TOPICO = 3;

    private final QuestionRepository questoes;
    private final EditalTopicoRepository topicos;

    public EditalTopicosSync(QuestionRepository questoes, EditalTopicoRepository topicos) {
        this.questoes = questoes;
        this.topicos = topicos;
    }

    public record Resultado(int ativos, int criados, int desativados) {
    }

    @Transactional
    public Resultado sincronizar(Edital edital) {
        List<QuestionRepository.TopicCount> contagens = questoes.findTopicCounts(edital.getCertame(), null);
        Map<String, Long> porMateria = new HashMap<>();
        for (var c : contagens) {
            porMateria.merge(c.getMateria(), c.getTotal(), Long::sum);
        }
        long totalCertame = porMateria.values().stream().mapToLong(Long::longValue).sum();
        List<String> materias = porMateria.entrySet().stream()
                .filter(e -> e.getValue() >= MINIMO_POR_MATERIA)
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .map(Map.Entry::getKey).toList();

        Map<String, EditalTopico> existentes = new HashMap<>();
        for (EditalTopico t : topicos.findByEditalIdOrderByOrdemAsc(edital.getId())) {
            existentes.put(t.getChave(), t);
        }
        Map<String, EditalTopico> vistos = new LinkedHashMap<>();
        int ordem = 0;
        int criados = 0;
        for (String materia : materias) {
            int peso = peso(porMateria.get(materia), totalCertame);
            List<QuestionRepository.TopicCount> assuntos = new ArrayList<>(contagens.stream()
                    .filter(c -> materia.equals(c.getMateria()) && c.getAssunto() != null && !c.getAssunto().isBlank())
                    .toList());
            assuntos.sort(Comparator.comparingLong(QuestionRepository.TopicCount::getTotal).reversed()
                    .thenComparing(QuestionRepository.TopicCount::getAssunto));
            int miudos = 0;
            for (var a : assuntos) {
                if (a.getTotal() < MINIMO_POR_TOPICO) {
                    miudos += (int) a.getTotal();
                    continue;
                }
                String chave = ChaveTopico.de(materia, a.getAssunto());
                if (vistos.containsKey(chave)) {
                    continue;
                }
                String nome = a.getAssunto().equalsIgnoreCase(materia) ? "Visão geral de " + materia : a.getAssunto();
                EditalTopico t = existentes.get(chave);
                if (t == null) {
                    t = new EditalTopico();
                    t.setEditalId(edital.getId());
                    t.setChave(chave);
                    criados++;
                }
                preencher(t, materia, nome, ++ordem, peso, (int) a.getTotal());
                t.setAssunto(a.getAssunto().length() > 120 ? a.getAssunto().substring(0, 120) : a.getAssunto());
                vistos.put(chave, t);
            }
            if (miudos > 0) {
                // assuntos pequenos viram um topico "demais assuntos" para nao sumirem do edital
                String chave = ChaveTopico.de(materia, "demais-assuntos");
                EditalTopico t = existentes.getOrDefault(chave, null);
                if (t == null) {
                    t = new EditalTopico();
                    t.setEditalId(edital.getId());
                    t.setChave(chave);
                    criados++;
                }
                preencher(t, materia, "Demais assuntos de " + materia, ++ordem, peso, miudos);
                t.setAssunto(null);
                vistos.put(chave, t);
            }
        }
        int desativados = 0;
        for (EditalTopico t : existentes.values()) {
            if (!vistos.containsKey(t.getChave()) && t.isAtivo()) {
                t.setAtivo(false);
                desativados++;
                vistos.put(t.getChave(), t);
            }
        }
        topicos.saveAll(vistos.values());
        int ativos = (int) vistos.values().stream().filter(EditalTopico::isAtivo).count();
        return new Resultado(ativos, criados, desativados);
    }

    private static void preencher(EditalTopico t, String materia, String nome, int ordem, int peso, int questoes) {
        t.setMateria(materia.length() > 60 ? materia.substring(0, 60) : materia);
        t.setNome(nome.length() > 200 ? nome.substring(0, 200) : nome);
        t.setOrdem(ordem);
        t.setPeso(peso);
        t.setQuestoes(questoes);
        t.setAtivo(true);
    }

    /** Peso da materia na prova pela fatia de questoes do certame: >=20% -> 3, >=8% -> 2, resto 1. */
    static int peso(long daMateria, long total) {
        if (total <= 0) {
            return 1;
        }
        double fatia = (double) daMateria / total;
        return fatia >= 0.20 ? 3 : fatia >= 0.08 ? 2 : 1;
    }
}
