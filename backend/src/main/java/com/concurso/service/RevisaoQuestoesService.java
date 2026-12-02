package com.concurso.service;

import com.concurso.domain.Attempt;
import com.concurso.domain.Concursos;
import com.concurso.domain.MarcacaoQuestao;
import com.concurso.domain.Question;
import com.concurso.repo.AttemptRepository;
import com.concurso.repo.MarcacaoQuestaoRepository;
import com.concurso.repo.QuestionRepository;
import com.concurso.web.Dtos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * Modo de revisao do aluno: as questoes que ele ja respondeu (ou marcou como duvida), separadas
 * pelo resultado da ultima resposta, com o detalhe de cada uma e a opcao de refaze-las.
 *
 * <p>O gabarito e o comentario so' sao revelados para questao que o proprio aluno ja respondeu:
 * a revisao nao vira atalho para ver resposta de questao inedita.</p>
 */
@Service
public class RevisaoQuestoesService {

    public enum Status { TODAS, ACERTEI, ERREI, DUVIDA, ERREI_ALGUMA_VEZ }

    static final int MAX_PAGINA = 50;
    static final int MAX_REFAZER = 50;

    private final AttemptRepository attempts;
    private final MarcacaoQuestaoRepository marcacoes;
    private final QuestionRepository questoes;
    private final AcessoService acesso;

    public RevisaoQuestoesService(AttemptRepository attempts, MarcacaoQuestaoRepository marcacoes,
                                  QuestionRepository questoes, AcessoService acesso) {
        this.attempts = attempts;
        this.marcacoes = marcacoes;
        this.questoes = questoes;
        this.acesso = acesso;
    }

    public record Filtro(String status, String concurso, String materia) {
    }

    public record ItemRevisao(Long questaoId, String materia, String assunto, String banca, Integer ano, String orgao,
                              String enunciado, int tentativas, int acertos, Boolean ultimaAcertou, Instant ultimaEm,
                              boolean duvida, boolean ativa, boolean noEscopo) {
    }

    public record Contagens(int todas, int acertei, int errei, int duvida, int erreiAlgumaVez) {
    }

    public record PaginaRevisao(List<ItemRevisao> itens, int total, int pagina, int tamanho, Contagens contagens,
                                List<String> materias) {
    }

    public record TentativaView(int escolhida, String letra, boolean acertou, Instant em) {
    }

    public record DetalheRevisao(Dtos.QuestionView questao, int correta, String gabarito, String explicacao,
                                 String fundamento, boolean duvida, List<TentativaView> tentativas) {
    }

    // ------------------------------------------------------------------ lista

    @Transactional(readOnly = true)
    public PaginaRevisao listar(Long usuarioId, Filtro filtro, int pagina, int tamanho) {
        if (pagina < 0 || tamanho < 1 || tamanho > MAX_PAGINA) {
            throw new IllegalArgumentException("Página inválida (até " + MAX_PAGINA + " itens por página).");
        }
        Status status = status(filtro.status());
        List<ItemRevisao> todos = itens(usuarioId);
        String concurso = Concursos.normalizar(filtro.concurso());
        boolean todosConcursos = concurso == null || "TODOS".equals(concurso);
        Map<Long, Question> porId = new HashMap<>();
        // o filtro por certame precisa das etiquetas: carrega so' quando pedido
        if (!todosConcursos) {
            questoes.findAllById(todos.stream().map(ItemRevisao::questaoId).toList())
                    .forEach(q -> porId.put(q.getId(), q));
        }
        List<ItemRevisao> doEscopo = todos.stream()
                .filter(i -> todosConcursos || (porId.containsKey(i.questaoId())
                        && porId.get(i.questaoId()).getConcursos().contains(concurso)))
                .toList();
        List<String> materias = doEscopo.stream().map(ItemRevisao::materia).collect(Collectors.toCollection(TreeSet::new))
                .stream().toList();
        String materia = filtro.materia() == null || filtro.materia().isBlank() ? null : filtro.materia().trim();
        List<ItemRevisao> daMateria = doEscopo.stream()
                .filter(i -> materia == null || materia.equals(i.materia())).toList();
        Contagens contagens = new Contagens(daMateria.size(),
                (int) daMateria.stream().filter(i -> Boolean.TRUE.equals(i.ultimaAcertou())).count(),
                (int) daMateria.stream().filter(i -> Boolean.FALSE.equals(i.ultimaAcertou())).count(),
                (int) daMateria.stream().filter(ItemRevisao::duvida).count(),
                (int) daMateria.stream().filter(i -> i.tentativas() > i.acertos()).count());
        List<ItemRevisao> filtrados = daMateria.stream().filter(i -> combina(i, status)).toList();
        int de = Math.min(filtrados.size(), pagina * tamanho);
        int ate = Math.min(filtrados.size(), de + tamanho);
        return new PaginaRevisao(filtrados.subList(de, ate), filtrados.size(), pagina, tamanho, contagens, materias);
    }

    static boolean combina(ItemRevisao i, Status s) {
        return switch (s) {
            case TODAS -> true;
            case ACERTEI -> Boolean.TRUE.equals(i.ultimaAcertou());
            case ERREI -> Boolean.FALSE.equals(i.ultimaAcertou());
            case DUVIDA -> i.duvida();
            case ERREI_ALGUMA_VEZ -> i.tentativas() > i.acertos();
        };
    }

    static Status status(String texto) {
        if (texto == null || texto.isBlank()) {
            return Status.TODAS;
        }
        try {
            return Status.valueOf(texto.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Filtro inválido. Use TODAS, ACERTEI, ERREI, DUVIDA ou ERREI_ALGUMA_VEZ.");
        }
    }

    /** Respondidas + marcadas como duvida, das mais recentes para as mais antigas. */
    List<ItemRevisao> itens(Long usuarioId) {
        Map<Long, AttemptRepository.ResumoQuestao> resumo = new LinkedHashMap<>();
        for (var r : attempts.findResumoPorQuestao(usuarioId)) {
            resumo.put(r.getQuestionId(), r);
        }
        Set<Long> duvidas = marcacoes.findByUsuarioIdAndDuvidaTrue(usuarioId).stream()
                .map(MarcacaoQuestao::getQuestionId).collect(Collectors.toSet());
        Set<Long> ids = new java.util.HashSet<>(resumo.keySet());
        ids.addAll(duvidas);
        if (ids.isEmpty()) {
            return List.of();
        }
        Set<String> escopo = acesso.certamesDe(usuarioId);
        List<ItemRevisao> itens = new ArrayList<>();
        for (Question q : questoes.findAllById(ids)) {
            var r = resumo.get(q.getId());
            itens.add(new ItemRevisao(q.getId(), q.getMateria(), q.getAssunto(), q.getBanca(), q.getAno(), q.getOrgao(),
                    resumir(q.getEnunciado()), r == null ? 0 : (int) r.getTentativas(), r == null ? 0 : (int) r.getAcertos(),
                    r == null ? null : r.getUltimaAcertou(), r == null ? null : instante(r.getUltimaEm()),
                    duvidas.contains(q.getId()), q.isAtiva(),
                    escopo.isEmpty() || q.getConcursos().stream().anyMatch(escopo::contains)));
        }
        itens.sort(Comparator.comparing((ItemRevisao i) -> i.ultimaEm() == null ? Instant.MAX : i.ultimaEm())
                .reversed().thenComparing(ItemRevisao::questaoId));
        return itens;
    }

    static String resumir(String enunciado) {
        String t = enunciado == null ? "" : enunciado.replaceAll("\\s+", " ").trim();
        return t.length() <= 240 ? t : t.substring(0, 237) + "…";
    }

    static Instant instante(Object valor) {
        if (valor == null) return null;
        if (valor instanceof Instant i) return i;
        if (valor instanceof OffsetDateTime o) return o.toInstant();
        if (valor instanceof java.time.ZonedDateTime z) return z.toInstant();
        if (valor instanceof Timestamp t) return t.toInstant();
        if (valor instanceof LocalDateTime l) return l.toInstant(ZoneOffset.UTC);
        return null;
    }

    // ------------------------------------------------------------------ detalhe

    @Transactional(readOnly = true)
    public DetalheRevisao detalhe(Long usuarioId, Long questaoId) {
        List<Attempt> tentativas = attempts.findByUsuarioIdAndQuestionIdOrderByCriadaEmDesc(usuarioId, questaoId);
        if (tentativas.isEmpty()) {
            // sem resposta do aluno, a revisao nao revela gabarito
            throw new RecursoNaoEncontradoException("Você ainda não respondeu esta questão.");
        }
        Question q = questoes.findById(questaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Questão não encontrada."));
        boolean duvida = marcacoes.findByUsuarioIdAndQuestionId(usuarioId, questaoId)
                .map(MarcacaoQuestao::isDuvida).orElse(false);
        List<TentativaView> hist = tentativas.stream().limit(20)
                .map(a -> new TentativaView(a.getEscolhida(), letra(a.getEscolhida()), a.isAcertou(), a.getCriadaEm()))
                .toList();
        return new DetalheRevisao(QuestaoService.toView(q), q.getCorreta(), letra(q.getCorreta()), q.getExplicacao(),
                q.getFundamento(), duvida, hist);
    }

    private static String letra(Integer i) {
        return i == null || i < 0 || i > 25 ? "?" : String.valueOf((char) ('A' + i));
    }

    // ------------------------------------------------------------------ duvida

    @Transactional
    public boolean marcarDuvida(Long usuarioId, Long questaoId, boolean duvida) {
        if (questaoId == null || !questoes.existsById(questaoId)) {
            throw new RecursoNaoEncontradoException("Questão não encontrada.");
        }
        MarcacaoQuestao m = marcacoes.findByUsuarioIdAndQuestionId(usuarioId, questaoId).orElse(null);
        if (m == null) {
            if (!duvida) {
                return false;
            }
            m = new MarcacaoQuestao(usuarioId, questaoId);
        }
        m.setDuvida(duvida);
        m.setAtualizadaEm(Instant.now());
        marcacoes.save(m);
        return duvida;
    }

    @Transactional(readOnly = true)
    public Set<Long> duvidas(Long usuarioId, List<Long> ids) {
        Set<Long> pedidas = Set.copyOf(ids);
        return marcacoes.findByUsuarioIdAndDuvidaTrue(usuarioId).stream().map(MarcacaoQuestao::getQuestionId)
                .filter(pedidas::contains).collect(Collectors.toSet());
    }

    // ------------------------------------------------------------------ refazer

    /**
     * Monta uma sessao para refazer: questoes do filtro que ainda estao em circulacao e dentro do
     * plano do aluno (senao o responder recusaria). Sem gabarito, como qualquer sessao.
     */
    @Transactional(readOnly = true)
    public List<Dtos.QuestionView> refazer(Long usuarioId, Filtro filtro, int quantidade, boolean embaralhar) {
        if (quantidade < 1 || quantidade > MAX_REFAZER) {
            throw new IllegalArgumentException("Escolha de 1 a " + MAX_REFAZER + " questões para refazer.");
        }
        PaginaRevisao todas = listar(usuarioId, filtro, 0, MAX_PAGINA);
        List<ItemRevisao> candidatos = new ArrayList<>();
        int pagina = 0;
        PaginaRevisao atual = todas;
        while (true) {
            atual.itens().stream().filter(i -> i.ativa() && i.noEscopo()).forEach(candidatos::add);
            if ((pagina + 1) * MAX_PAGINA >= atual.total()) {
                break;
            }
            pagina++;
            atual = listar(usuarioId, filtro, pagina, MAX_PAGINA);
        }
        if (embaralhar) {
            Collections.shuffle(candidatos);
        }
        List<Long> ids = candidatos.stream().limit(quantidade).map(ItemRevisao::questaoId).toList();
        Map<Long, Question> porId = new HashMap<>();
        questoes.findAllById(ids).forEach(q -> porId.put(q.getId(), q));
        return ids.stream().map(porId::get).filter(java.util.Objects::nonNull).map(QuestaoService::toView).toList();
    }
}
