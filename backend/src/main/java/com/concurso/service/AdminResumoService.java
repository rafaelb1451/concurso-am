package com.concurso.service;

import com.concurso.domain.Plano;
import com.concurso.domain.Question;
import com.concurso.domain.ReporteQuestao;
import com.concurso.domain.StatusAssinatura;
import com.concurso.repo.AssinaturaRepository;
import com.concurso.repo.DenunciaComentarioRepository;
import com.concurso.repo.PlanoRepository;
import com.concurso.repo.QuestionRepository;
import com.concurso.repo.ReporteQuestaoRepository;
import com.concurso.repo.UsuarioRepository;
import com.concurso.domain.DenunciaComentario;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Numeros de operacao do painel admin (resumo, pendencias) e busca/circulacao de questoes. */
@Service
public class AdminResumoService {

    private static final int MAX_BUSCA = 50;

    private final UsuarioRepository usuarios;
    private final AssinaturaRepository assinaturas;
    private final PlanoRepository planos;
    private final ReporteQuestaoRepository reportes;
    private final DenunciaComentarioRepository denuncias;
    private final QuestionRepository questoes;

    public AdminResumoService(UsuarioRepository usuarios, AssinaturaRepository assinaturas, PlanoRepository planos,
                              ReporteQuestaoRepository reportes, DenunciaComentarioRepository denuncias,
                              QuestionRepository questoes) {
        this.usuarios = usuarios;
        this.assinaturas = assinaturas;
        this.planos = planos;
        this.reportes = reportes;
        this.denuncias = denuncias;
        this.questoes = questoes;
    }

    public record PlanoContagem(String plano, long ativas) {
    }

    public record Resumo(long alunos, long novos7, long novos30, long assinaturasPagas, long emAtraso,
                         long canceladas, long novasAssinaturas30, long receitaMensalCentavos,
                         List<PlanoContagem> porPlano, long reportesAbertos, long denunciasAbertas,
                         long questoesAtivas, long questoesInativas) {
    }

    public record QuestaoAdmin(Long id, String materia, String assunto, String banca, Integer ano,
                               String origem, String enunciado, boolean ativa) {
    }

    /**
     * Receita mensal estimada = soma do valor dos planos das assinaturas pagas (nao manuais) ATIVAS
     * e EM_ATRASO; plano anual entra dividido por 12. E' uma estimativa, nao conciliacao do PagBank.
     */
    @Transactional(readOnly = true)
    public Resumo resumo() {
        Instant agora = Instant.now();
        Map<Long, Plano> porId = planos.findAll().stream().collect(Collectors.toMap(Plano::getId, Function.identity()));
        long receita = 0;
        long ativas = 0;
        long emAtraso = 0;
        long canceladas = 0;
        Map<String, Long> porPlano = new java.util.LinkedHashMap<>();
        for (Object[] linha : assinaturas.contagemPagas()) {
            Plano plano = porId.get((Long) linha[0]);
            StatusAssinatura status = (StatusAssinatura) linha[1];
            long total = (Long) linha[2];
            if (plano == null) {
                continue;
            }
            if (status == StatusAssinatura.ATIVA || status == StatusAssinatura.EM_ATRASO) {
                long mensal = "ANUAL".equalsIgnoreCase(plano.getCiclo())
                        ? plano.getValorCentavos() / 12 : plano.getValorCentavos();
                receita += mensal * total;
                porPlano.merge(plano.getNome(), total, Long::sum);
            }
            if (status == StatusAssinatura.ATIVA) {
                ativas += total;
            } else if (status == StatusAssinatura.EM_ATRASO) {
                emAtraso += total;
            } else if (status == StatusAssinatura.CANCELADA) {
                canceladas += total;
            }
        }
        return new Resumo(usuarios.count(),
                usuarios.countByCriadaEmAfter(agora.minus(Duration.ofDays(7))),
                usuarios.countByCriadaEmAfter(agora.minus(Duration.ofDays(30))),
                ativas + emAtraso, emAtraso, canceladas,
                assinaturas.contarNovasPagas(agora.minus(Duration.ofDays(30)),
                        List.of(StatusAssinatura.ATIVA, StatusAssinatura.EM_ATRASO,
                                StatusAssinatura.CANCELADA, StatusAssinatura.EXPIRADA)),
                receita,
                porPlano.entrySet().stream().map(e -> new PlanoContagem(e.getKey(), e.getValue())).toList(),
                reportes.countByStatus(ReporteQuestao.Status.ABERTO),
                denuncias.countByStatus(DenunciaComentario.Status.ABERTA),
                questoes.countByAtivaTrue(), questoes.countByAtivaFalse());
    }

    /** Busca questoes (inclusive inativas) por id, trecho do enunciado, assunto ou banca. */
    @Transactional(readOnly = true)
    public List<QuestaoAdmin> buscar(String q, String materia, String situacao) {
        String termo = q == null ? "" : q.strip().toLowerCase(Locale.ROOT);
        if (termo.matches("\\d{1,18}")) {
            // número puro = id da questão (não faz busca de texto, que casaria qualquer dígito)
            return questoes.findById(Long.parseLong(termo)).map(x -> List.of(view(x))).orElse(List.of());
        }
        String mat = materia == null ? "" : materia.strip();
        int sit = switch (situacao == null ? "" : situacao.toUpperCase(Locale.ROOT)) {
            case "ATIVAS" -> 1;
            case "INATIVAS" -> 2;
            default -> 0;
        };
        return questoes.buscarAdmin(termo, mat, sit, PageRequest.of(0, MAX_BUSCA)).stream()
                .map(AdminResumoService::view).toList();
    }

    /** Tira a questao de circulacao (ou devolve), sem apagar: o historico de respostas continua valendo. */
    @Transactional
    public QuestaoAdmin definirAtiva(Long id, boolean ativa) {
        Question q = questoes.findById(id).orElseThrow(() -> new IllegalArgumentException("Questão não encontrada."));
        q.setAtiva(ativa);
        q.setCirculacaoManual(true);
        return view(q);
    }

    private static QuestaoAdmin view(Question q) {
        String e = q.getEnunciado() == null ? "" : q.getEnunciado();
        return new QuestaoAdmin(q.getId(), q.getMateria(), q.getAssunto(), q.getBanca(), q.getAno(),
                q.getOrigem() == null ? null : q.getOrigem().name(),
                e.length() > 280 ? e.substring(0, 280) + "…" : e, q.isAtiva());
    }
}
