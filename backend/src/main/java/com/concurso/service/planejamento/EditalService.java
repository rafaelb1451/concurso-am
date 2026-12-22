package com.concurso.service.planejamento;

import com.concurso.domain.Concursos;
import com.concurso.domain.Edital;
import com.concurso.domain.EditalTopico;
import com.concurso.domain.MaterialEstudo;
import com.concurso.domain.ProgressoTopico;
import com.concurso.domain.RevisaoAgendada;
import com.concurso.repo.AttemptRepository;
import com.concurso.repo.EditalRepository;
import com.concurso.repo.EditalTopicoRepository;
import com.concurso.repo.MaterialEstudoRepository;
import com.concurso.repo.PlanoEstudoRepository;
import com.concurso.repo.ProgressoTopicoRepository;
import com.concurso.repo.QuestionRepository;
import com.concurso.service.MaterialPdfService;
import com.concurso.service.RecursoNaoEncontradoException;
import com.concurso.web.DtosPlanejamento.EditalAdminRequest;
import com.concurso.web.DtosPlanejamento.EditalDetalheView;
import com.concurso.web.DtosPlanejamento.EditalResumoView;
import com.concurso.web.DtosPlanejamento.MateriaView;
import com.concurso.web.DtosPlanejamento.MaterialLink;
import com.concurso.web.DtosPlanejamento.ProgressoView;
import com.concurso.web.DtosPlanejamento.TopicoView;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Central de editais: catalogo com filtros, edital verticalizado com o progresso do aluno e a
 * manutencao dos dados operacionais (situacao e datas) pelo admin.
 */
@Service
public class EditalService {

    private static final Pattern URL_HTTPS = Pattern.compile("^https://[\\w.-]+(?:/[\\w\\-./?%&=+#~:]*)?$");

    private final EditalRepository editais;
    private final EditalTopicoRepository topicos;
    private final ProgressoTopicoRepository progresso;
    private final RevisaoEspacadaService revisoes;
    private final AttemptRepository attempts;
    private final MaterialEstudoRepository materiais;
    private final QuestionRepository questoes;
    private final MaterialPdfService materialPdf;
    private final PlanoEstudoRepository planos;
    private final Clock relogio;

    public EditalService(EditalRepository editais, EditalTopicoRepository topicos, ProgressoTopicoRepository progresso,
                         RevisaoEspacadaService revisoes, AttemptRepository attempts, MaterialEstudoRepository materiais,
                         QuestionRepository questoes, MaterialPdfService materialPdf, PlanoEstudoRepository planos,
                         Clock relogio) {
        this.editais = editais;
        this.topicos = topicos;
        this.progresso = progresso;
        this.revisoes = revisoes;
        this.attempts = attempts;
        this.materiais = materiais;
        this.questoes = questoes;
        this.materialPdf = materialPdf;
        this.planos = planos;
        this.relogio = relogio;
    }

    public record Filtro(String area, String uf, String escolaridade, String situacao, String busca) {
    }

    // ------------------------------------------------------------------ catalogo

    @Transactional(readOnly = true)
    public List<EditalResumoView> listar(Filtro f) {
        LocalDate hoje = LocalDate.now(relogio);
        Map<Long, int[]> contagens = new HashMap<>();
        Map<Long, java.util.Set<String>> materiasPorEdital = new HashMap<>();
        for (EditalTopico t : topicos.findAll()) {
            if (t.isAtivo()) {
                contagens.computeIfAbsent(t.getEditalId(), k -> new int[2])[1]++;
                materiasPorEdital.computeIfAbsent(t.getEditalId(), k -> new java.util.HashSet<>()).add(t.getMateria());
            }
        }
        String busca = f.busca() == null ? "" : normalizar(f.busca());
        return editais.findAllByOrderByTituloAsc().stream()
                .filter(e -> vazio(f.area()) || e.getArea().name().equalsIgnoreCase(f.area()))
                .filter(e -> vazio(f.uf()) || f.uf().equalsIgnoreCase(e.getUf() == null ? "BR" : e.getUf()))
                .filter(e -> vazio(f.escolaridade()) || e.getEscolaridade().name().equalsIgnoreCase(f.escolaridade())
                        || e.getEscolaridade() == Edital.Escolaridade.MEDIO_SUPERIOR)
                .filter(e -> vazio(f.situacao()) || e.situacaoEm(hoje).name().equalsIgnoreCase(f.situacao()))
                .filter(e -> busca.isEmpty() || normalizar(e.getTitulo() + " " + e.getCertame() + " "
                        + (e.getBanca() == null ? "" : e.getBanca())).contains(busca))
                .map(e -> resumo(e, hoje, materiasPorEdital.getOrDefault(e.getId(), java.util.Set.of()).size(),
                        contagens.getOrDefault(e.getId(), new int[2])[1]))
                .sorted(Comparator.comparing((EditalResumoView v) -> ordemSituacao(v.situacao()))
                        .thenComparing(v -> v.inscricoesFim() == null ? LocalDate.MAX : v.inscricoesFim())
                        .thenComparing(EditalResumoView::titulo))
                .toList();
    }

    /** Edital (certame e titulo) que cobra cada materia, para as paginas publicas. */
    public record EditalDaMateria(String certame, String titulo) {
    }

    @Transactional(readOnly = true)
    public Map<String, List<EditalDaMateria>> editaisPorMateria() {
        Map<Long, java.util.Set<String>> materiasPorEdital = new HashMap<>();
        for (EditalTopico t : topicos.findAll()) {
            if (t.isAtivo()) {
                materiasPorEdital.computeIfAbsent(t.getEditalId(), k -> new java.util.HashSet<>()).add(t.getMateria());
            }
        }
        Map<String, List<EditalDaMateria>> saida = new LinkedHashMap<>();
        for (Edital e : editais.findAllByOrderByTituloAsc()) {
            for (String materia : materiasPorEdital.getOrDefault(e.getId(), java.util.Set.of())) {
                saida.computeIfAbsent(materia, k -> new ArrayList<>()).add(new EditalDaMateria(e.getCertame(), e.getTitulo()));
            }
        }
        return saida;
    }

    private static int ordemSituacao(String situacao) {
        return switch (situacao) {
            case "ABERTO" -> 0;
            case "PREVISTO" -> 1;
            case "AUTORIZADO" -> 2;
            case "A_CONFIRMAR" -> 3;
            default -> 4;
        };
    }

    EditalResumoView resumo(Edital e, LocalDate hoje, int materias, int totalTopicos) {
        Edital.Situacao situacao = e.situacaoEm(hoje);
        Integer dias = situacao == Edital.Situacao.ABERTO && e.getInscricoesFim() != null
                ? (int) ChronoUnit.DAYS.between(hoje, e.getInscricoesFim()) : null;
        return new EditalResumoView(e.getCertame(), e.getTitulo(), e.getOrgao(), e.getCargo(), e.getBanca(),
                e.getArea().name(), e.getEscolaridade().name(), e.getUf(), situacao.name(),
                e.getInscricoesInicio(), e.getInscricoesFim(), e.getDataProva(), e.getVagas(), e.getRemuneracao(),
                e.getLinkOficial(), materias, totalTopicos, dias);
    }

    // ------------------------------------------------------------------ edital verticalizado

    @Transactional(readOnly = true)
    public Edital edital(String certame) {
        String codigo = Concursos.normalizar(certame);
        if (!Concursos.valido(codigo)) {
            throw new IllegalArgumentException("Certame inválido.");
        }
        return editais.findByCertame(codigo)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Edital não encontrado."));
    }

    @Transactional(readOnly = true)
    public EditalDetalheView detalhe(String certame, Long usuarioId) {
        Edital edital = edital(certame);
        LocalDate hoje = LocalDate.now(relogio);
        List<EditalTopico> lista = topicos.findByEditalIdAndAtivoTrueOrderByOrdemAsc(edital.getId());

        Map<String, ProgressoTopico> prog = new HashMap<>();
        Map<String, LocalDate> proximaRevisao = new HashMap<>();
        Map<String, long[]> stats = new HashMap<>();
        if (usuarioId != null) {
            for (ProgressoTopico p : progresso.findByUsuarioIdAndEditalId(usuarioId, edital.getId())) {
                prog.put(p.getChave(), p);
            }
            for (RevisaoAgendada r : revisoes.pendentes(usuarioId, edital.getId())) {
                proximaRevisao.putIfAbsent(r.getChave(), r.getDevidaEm());
            }
            for (var s : attempts.findAssuntoStats(usuarioId)) {
                long[] v = stats.computeIfAbsent(ChaveTopico.de(s.getMateria(), s.getAssunto()), k -> new long[2]);
                v[0] += s.getRespondidas();
                v[1] += s.getAcertos();
            }
        }
        Map<String, List<MaterialLink>> materiaisPorChave = new HashMap<>();
        Map<String, List<MaterialLink>> materiaisPorMateria = new HashMap<>();
        ligarMateriais(edital.getCertame(), materiaisPorChave, materiaisPorMateria);

        Map<String, List<EditalTopico>> porMateria = new LinkedHashMap<>();
        for (EditalTopico t : lista) {
            porMateria.computeIfAbsent(t.getMateria(), k -> new ArrayList<>()).add(t);
        }
        List<MateriaView> materias = new ArrayList<>();
        int estudadosTotal = 0;
        for (var e : porMateria.entrySet()) {
            List<TopicoView> views = new ArrayList<>();
            int estudados = 0;
            for (EditalTopico t : e.getValue()) {
                ProgressoTopico p = prog.get(t.getChave());
                String status = p == null ? ProgressoTopico.Status.NAO_INICIADO.name() : p.getStatus().name();
                if (p != null && p.getStatus() == ProgressoTopico.Status.ESTUDADO) {
                    estudados++;
                }
                long[] st = stats.get(t.getChave());
                views.add(new TopicoView(t.getChave(), t.getPaiChave(), t.getNome(), t.getAssunto(), t.getOrdem(), t.getQuestoes(),
                        status, p == null ? null : p.getEstudadoEm(), st == null ? null : st[0],
                        st == null ? null : st[1], materiaisPorChave.getOrDefault(t.getChave(), List.of()),
                        proximaRevisao.get(t.getChave())));
            }
            estudadosTotal += estudados;
            materias.add(new MateriaView(e.getKey(), e.getValue().get(0).getPeso(), e.getValue().size(), estudados,
                    percentual(estudados, e.getValue().size()), views,
                    materiaisPorMateria.getOrDefault(e.getKey(), List.of())));
        }
        boolean planoAtivo = usuarioId != null && planos.findByUsuarioId(usuarioId)
                .map(p -> p.getEditalId().equals(edital.getId())).orElse(false);
        return new EditalDetalheView(resumo(edital, hoje, materias.size(), lista.size()), lista.size(),
                estudadosTotal, percentual(estudadosTotal, lista.size()), materias, planoAtivo);
    }

    private record Contagem(String getMateria, String getAssunto, long getTotal)
            implements QuestionRepository.TopicCount {
    }

    /** Liga cada material do certame aos topicos que ele cobre (por assunto) ou a materia inteira. */
    private void ligarMateriais(String certame, Map<String, List<MaterialLink>> porChave,
                                Map<String, List<MaterialLink>> porMateria) {
        List<MaterialEstudo> doCertame = materiais.findByConcursoOrderByOrdemAsc(certame);
        if (doCertame.isEmpty()) {
            return;
        }
        // copia simples: a projecao do Spring Data e' um proxy, lento para ler milhares de vezes por material
        List<QuestionRepository.TopicCount> todos = questoes.findTopicCounts(null, null).stream()
                .<QuestionRepository.TopicCount>map(t -> new Contagem(t.getMateria(), t.getAssunto(), t.getTotal()))
                .toList();
        for (MaterialEstudo m : doCertame) {
            MaterialLink link = new MaterialLink(m.getSlug(), m.getTitulo());
            for (MaterialPdfService.Topico t : materialPdf.topicosCobertos(m, todos)) {
                if (t.assunto() == null) {
                    adicionar(porMateria, t.materia(), link);
                } else {
                    adicionar(porChave, ChaveTopico.de(t.materia(), t.assunto()), link);
                }
            }
        }
    }

    private static void adicionar(Map<String, List<MaterialLink>> mapa, String chave, MaterialLink link) {
        List<MaterialLink> lista = mapa.computeIfAbsent(chave, k -> new ArrayList<>());
        if (lista.stream().noneMatch(l -> l.slug().equals(link.slug())) && lista.size() < 5) {
            lista.add(link);
        }
    }

    // ------------------------------------------------------------------ progresso

    @Transactional
    public ProgressoView marcar(Long usuarioId, String certame, String chave, String statusTexto) {
        Edital edital = edital(certame);
        EditalTopico topico = topicoAtivo(edital, chave);
        ProgressoTopico.Status status;
        try {
            status = ProgressoTopico.Status.valueOf(statusTexto == null ? "" : statusTexto.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Status inválido. Use NAO_INICIADO, ESTUDANDO ou ESTUDADO.");
        }
        LocalDate hoje = LocalDate.now(relogio);
        ProgressoTopico p = progresso.findByUsuarioIdAndEditalIdAndChave(usuarioId, edital.getId(), topico.getChave())
                .orElse(null);
        if (status == ProgressoTopico.Status.NAO_INICIADO) {
            if (p != null) {
                progresso.delete(p);
            }
            revisoes.cancelarPendentes(usuarioId, edital.getId(), topico.getChave());
            return new ProgressoView(topico.getChave(), status.name(), null, 0);
        }
        if (p == null) {
            p = new ProgressoTopico();
            p.setUsuarioId(usuarioId);
            p.setEditalId(edital.getId());
            p.setChave(topico.getChave());
        }
        int agendadas = 0;
        if (status == ProgressoTopico.Status.ESTUDADO) {
            if (p.getStatus() != ProgressoTopico.Status.ESTUDADO) {
                p.setEstudadoEm(hoje);
                agendadas = revisoes.agendar(usuarioId, edital.getId(), topico.getChave(), hoje);
            }
        } else {
            p.setEstudadoEm(null);
            revisoes.cancelarPendentes(usuarioId, edital.getId(), topico.getChave());
        }
        p.setStatus(status);
        p.setAtualizadoEm(Instant.now(relogio));
        progresso.save(p);
        return new ProgressoView(topico.getChave(), status.name(), p.getEstudadoEm(), agendadas);
    }

    EditalTopico topicoAtivo(Edital edital, String chave) {
        if (!ChaveTopico.valida(chave)) {
            throw new IllegalArgumentException("Tópico inválido.");
        }
        return topicos.findByEditalIdAndAtivoTrueOrderByOrdemAsc(edital.getId()).stream()
                .filter(t -> t.getChave().equals(chave)).findFirst()
                .orElseThrow(() -> new RecursoNaoEncontradoException("Tópico não encontrado neste edital."));
    }

    // ------------------------------------------------------------------ admin

    @Transactional
    public EditalResumoView atualizar(String certame, EditalAdminRequest r) {
        Edital e = edital(certame);
        if (r.situacao() != null) {
            try {
                e.setSituacao(Edital.Situacao.valueOf(r.situacao().trim().toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException("Situação inválida.");
            }
        }
        if (r.inscricoesInicio() != null && r.inscricoesFim() != null && r.inscricoesFim().isBefore(r.inscricoesInicio())) {
            throw new IllegalArgumentException("O fim das inscrições não pode ser antes do início.");
        }
        if (r.vagas() != null && (r.vagas() < 0 || r.vagas() > 100_000)) {
            throw new IllegalArgumentException("Número de vagas inválido.");
        }
        String link = r.linkOficial() == null ? null : r.linkOficial().trim();
        if (link != null && !link.isEmpty() && (link.length() > 300 || !URL_HTTPS.matcher(link).matches())) {
            throw new IllegalArgumentException("O link oficial precisa ser uma URL https válida.");
        }
        String remuneracao = r.remuneracao() == null ? null : r.remuneracao().trim();
        if (remuneracao != null && remuneracao.length() > 80) {
            throw new IllegalArgumentException("Remuneração: no máximo 80 caracteres.");
        }
        e.setInscricoesInicio(r.inscricoesInicio());
        e.setInscricoesFim(r.inscricoesFim());
        e.setDataProva(r.dataProva());
        e.setVagas(r.vagas());
        e.setRemuneracao(remuneracao == null || remuneracao.isEmpty() ? null : remuneracao);
        e.setLinkOficial(link == null || link.isEmpty() ? null : link);
        e.setAtualizadoEm(Instant.now(relogio));
        editais.save(e);
        List<EditalTopico> ativos = topicos.findByEditalIdAndAtivoTrueOrderByOrdemAsc(e.getId());
        return resumo(e, LocalDate.now(relogio),
                (int) ativos.stream().map(EditalTopico::getMateria).distinct().count(), ativos.size());
    }

    // ------------------------------------------------------------------ util

    static int percentual(int parte, int total) {
        return total == 0 ? 0 : (int) Math.round(100.0 * parte / total);
    }

    private static boolean vazio(String s) {
        return s == null || s.isBlank() || "TODOS".equalsIgnoreCase(s) || "TODAS".equalsIgnoreCase(s);
    }

    private static String normalizar(String s) {
        return java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT).trim();
    }
}
