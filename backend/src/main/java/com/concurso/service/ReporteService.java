package com.concurso.service;

import com.concurso.domain.Question;
import com.concurso.domain.ReporteQuestao;
import com.concurso.repo.QuestionRepository;
import com.concurso.repo.ReporteQuestaoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Reportes de erro em questao: o aluno aponta, o admin trata. */
@Service
public class ReporteService {

    private static final int MAX_TEXTO = 1000;

    private final ReporteQuestaoRepository reportes;
    private final QuestionRepository questoes;

    public ReporteService(ReporteQuestaoRepository reportes, QuestionRepository questoes) {
        this.reportes = reportes;
        this.questoes = questoes;
    }

    public record ReporteView(Long id, Long questaoId, String materia, String assunto, String banca,
                              String enunciado, List<String> alternativas, int correta, String motivo,
                              String descricao, String status, String resposta, Instant criadoEm,
                              Instant resolvidoEm, boolean autorAnonimizado) {
    }

    @Transactional
    public ReporteQuestao reportar(Long usuarioId, Long questaoId, String motivo, String descricao) {
        if (!questoes.existsById(questaoId)) {
            throw new IllegalArgumentException("Questão não encontrada.");
        }
        ReporteQuestao.Motivo m = motivo(motivo);
        String texto = limpar(descricao);
        if (m == ReporteQuestao.Motivo.OUTRO && texto == null) {
            throw new IllegalArgumentException("Descreva o problema encontrado.");
        }
        if (reportes.existsByQuestionIdAndUsuarioIdAndStatus(questaoId, usuarioId, ReporteQuestao.Status.ABERTO)) {
            throw new IllegalArgumentException("Você já reportou esta questão. Estamos analisando.");
        }
        ReporteQuestao r = new ReporteQuestao();
        r.setQuestionId(questaoId);
        r.setUsuarioId(usuarioId);
        r.setMotivo(m);
        r.setDescricao(texto);
        return reportes.save(r);
    }

    @Transactional(readOnly = true)
    public List<ReporteView> listar(String status) {
        List<ReporteQuestao> lista = status == null || status.isBlank() || "TODOS".equalsIgnoreCase(status)
                ? reportes.findTop200ByOrderByCriadoEmDesc()
                : reportes.findTop200ByStatusOrderByCriadoEmDesc(status(status));
        Map<Long, Question> porId = questoes.findAllById(
                        lista.stream().map(ReporteQuestao::getQuestionId).distinct().toList())
                .stream().collect(Collectors.toMap(Question::getId, Function.identity()));
        return lista.stream().map(r -> {
            Question q = porId.get(r.getQuestionId());
            return new ReporteView(r.getId(), r.getQuestionId(),
                    q == null ? null : q.getMateria(), q == null ? null : q.getAssunto(),
                    q == null ? null : q.getBanca(), q == null ? null : q.getEnunciado(),
                    q == null ? List.of() : List.copyOf(q.getAlternativas()),
                    q == null || q.getCorreta() == null ? -1 : q.getCorreta(),
                    r.getMotivo().name(), r.getDescricao(), r.getStatus().name(), r.getResposta(),
                    r.getCriadoEm(), r.getResolvidoEm(), r.getUsuarioId() == null);
        }).toList();
    }

    @Transactional(readOnly = true)
    public long abertos() {
        return reportes.countByStatus(ReporteQuestao.Status.ABERTO);
    }

    @Transactional
    public void tratar(Long id, String status, String resposta) {
        ReporteQuestao r = reportes.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Reporte não encontrado."));
        ReporteQuestao.Status novo = status(status);
        r.setStatus(novo);
        r.setResposta(limpar(resposta));
        r.setResolvidoEm(novo == ReporteQuestao.Status.ABERTO ? null : Instant.now());
    }

    /** LGPD: ao excluir a conta, o reporte fica sem autor. */
    @Transactional
    public void anonimizar(Long usuarioId) {
        reportes.anonimizar(usuarioId);
    }

    private static ReporteQuestao.Motivo motivo(String valor) {
        try {
            return ReporteQuestao.Motivo.valueOf(valor == null ? "" : valor.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Motivo inválido.");
        }
    }

    private static ReporteQuestao.Status status(String valor) {
        try {
            return ReporteQuestao.Status.valueOf(valor == null ? "" : valor.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Status inválido.");
        }
    }

    private static String limpar(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        String t = texto.strip();
        return t.length() > MAX_TEXTO ? t.substring(0, MAX_TEXTO) : t;
    }
}
