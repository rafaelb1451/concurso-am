package com.concurso.service.planejamento;

import com.concurso.domain.Edital;
import com.concurso.domain.EditalTopico;
import com.concurso.domain.PlanoEstudo;
import com.concurso.domain.PlanoMateria;
import com.concurso.domain.ProgressoTopico;
import com.concurso.domain.RevisaoAgendada;
import com.concurso.domain.SessaoEstudo;
import com.concurso.repo.EditalRepository;
import com.concurso.repo.EditalTopicoRepository;
import com.concurso.repo.PlanoEstudoRepository;
import com.concurso.repo.PlanoMateriaRepository;
import com.concurso.repo.ProgressoTopicoRepository;
import com.concurso.repo.SessaoEstudoRepository;
import com.concurso.service.RecursoNaoEncontradoException;
import com.concurso.service.planejamento.MotorCronograma.Dia;
import com.concurso.service.planejamento.MotorCronograma.Tarefa;
import com.concurso.web.DtosPlanejamento.CronogramaView;
import com.concurso.web.DtosPlanejamento.DiaView;
import com.concurso.web.DtosPlanejamento.HojeView;
import com.concurso.web.DtosPlanejamento.PlanoRequest;
import com.concurso.web.DtosPlanejamento.PlanoView;
import com.concurso.web.DtosPlanejamento.ProgressoView;
import com.concurso.web.DtosPlanejamento.SessaoRequest;
import com.concurso.web.DtosPlanejamento.TarefaView;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Plano de estudos do aluno e o cronograma derivado dele. O cronograma nunca e' gravado: a cada
 * leitura o {@link MotorCronograma} recalcula a partir do plano, do progresso no edital e das
 * revisoes pendentes — marcar um topico como estudado ja reorganiza os proximos dias.
 */
@Service
public class PlanoEstudoService {

    static final int MAX_MINUTOS_DIA = 720;
    static final int HORIZONTE_PREVISAO = 120;
    static final Set<String> TIPOS_SESSAO = Set.of("TEORIA", "QUESTOES", "REVISAO");

    private final PlanoEstudoRepository planos;
    private final PlanoMateriaRepository planoMaterias;
    private final EditalRepository editais;
    private final EditalTopicoRepository topicos;
    private final ProgressoTopicoRepository progresso;
    private final RevisaoEspacadaService revisoes;
    private final EditalService editalService;
    private final SessaoEstudoRepository sessoes;
    private final Clock relogio;
    private com.concurso.repo.AttemptRepository attempts;

    /** Respostas do dia concluem a tarefa de questoes do topico (opcional para testes unitarios). */
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    void setAttempts(com.concurso.repo.AttemptRepository attempts) {
        this.attempts = attempts;
    }

    public PlanoEstudoService(PlanoEstudoRepository planos, PlanoMateriaRepository planoMaterias,
                              EditalRepository editais, EditalTopicoRepository topicos,
                              ProgressoTopicoRepository progresso, RevisaoEspacadaService revisoes,
                              EditalService editalService, SessaoEstudoRepository sessoes, Clock relogio) {
        this.planos = planos;
        this.planoMaterias = planoMaterias;
        this.editais = editais;
        this.topicos = topicos;
        this.progresso = progresso;
        this.revisoes = revisoes;
        this.editalService = editalService;
        this.sessoes = sessoes;
        this.relogio = relogio;
    }

    // ------------------------------------------------------------------ plano

    @Transactional
    public PlanoView salvar(Long usuarioId, PlanoRequest r) {
        if (r == null) {
            throw new IllegalArgumentException("Envie os dados do plano.");
        }
        Edital edital = editalService.edital(r.certame());
        List<EditalTopico> ativos = topicos.findByEditalIdAndAtivoTrueOrderByOrdemAsc(edital.getId());
        if (ativos.isEmpty()) {
            throw new IllegalArgumentException("Este edital ainda não tem tópicos para planejar.");
        }
        PlanoEstudo.Modo modo;
        try {
            modo = r.modo() == null ? PlanoEstudo.Modo.SEMANAL
                    : PlanoEstudo.Modo.valueOf(r.modo().trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Modo inválido. Use SEMANAL ou CICLO.");
        }
        int[] minutos = validarMinutos(r.minutosSemana());
        int bloco = r.blocoMinutos() == null ? 60 : r.blocoMinutos();
        if (bloco < 25 || bloco > 120) {
            throw new IllegalArgumentException("O bloco de estudo deve ter entre 25 e 120 minutos.");
        }
        Set<String> materias = new java.util.HashSet<>();
        ativos.forEach(t -> materias.add(t.getMateria()));
        Map<String, Integer> dificuldades = r.dificuldades() == null ? Map.of() : r.dificuldades();
        if (dificuldades.size() > 60) {
            throw new IllegalArgumentException("Matérias demais no plano.");
        }
        for (var e : dificuldades.entrySet()) {
            if (!materias.contains(e.getKey())) {
                throw new IllegalArgumentException("Matéria fora do edital: " + e.getKey());
            }
            if (e.getValue() == null || e.getValue() < 1 || e.getValue() > 3) {
                throw new IllegalArgumentException("Dificuldade deve ser 1 (fácil), 2 (média) ou 3 (difícil).");
            }
        }

        PlanoEstudo plano = planos.findByUsuarioId(usuarioId).orElseGet(PlanoEstudo::new);
        boolean trocouEdital = plano.getEditalId() != null && !plano.getEditalId().equals(edital.getId());
        plano.setUsuarioId(usuarioId);
        plano.setEditalId(edital.getId());
        if (trocouEdital || plano.getModo() != modo) {
            plano.setCicloPosicao(0);
        }
        plano.setModo(modo);
        plano.setMinutosSemana(minutos);
        plano.setBlocoMinutos(bloco);
        plano.setLembreteEmail(Boolean.TRUE.equals(r.lembreteEmail()));
        plano.setAtualizadoEm(Instant.now(relogio));
        plano = planos.save(plano);

        planoMaterias.deleteByPlanoId(plano.getId());
        planoMaterias.flush();
        for (var e : dificuldades.entrySet()) {
            planoMaterias.save(new PlanoMateria(plano.getId(), e.getKey(), e.getValue()));
        }
        return view(plano, edital, ativos);
    }

    static int[] validarMinutos(List<Integer> lista) {
        if (lista == null || lista.size() != 7) {
            throw new IllegalArgumentException("Informe os minutos disponíveis nos 7 dias da semana.");
        }
        int[] m = new int[7];
        int total = 0;
        for (int i = 0; i < 7; i++) {
            Integer v = lista.get(i);
            if (v == null || v < 0 || v > MAX_MINUTOS_DIA) {
                throw new IllegalArgumentException("Minutos por dia devem ficar entre 0 e " + MAX_MINUTOS_DIA + ".");
            }
            m[i] = v;
            total += v;
        }
        if (total < 25) {
            throw new IllegalArgumentException("Reserve pelo menos 25 minutos na semana para estudar.");
        }
        return m;
    }

    @Transactional(readOnly = true)
    public Optional<PlanoView> obter(Long usuarioId) {
        return planos.findByUsuarioId(usuarioId).map(p -> {
            Edital e = editais.findById(p.getEditalId()).orElseThrow();
            return view(p, e, topicos.findByEditalIdAndAtivoTrueOrderByOrdemAsc(e.getId()));
        });
    }

    @Transactional
    public void excluir(Long usuarioId) {
        planos.findByUsuarioId(usuarioId).ifPresent(p -> {
            planoMaterias.deleteByPlanoId(p.getId());
            planos.delete(p);
        });
    }

    // ------------------------------------------------------------------ cronograma

    @Transactional(readOnly = true)
    public CronogramaView cronograma(Long usuarioId, int dias) {
        if (dias < 1 || dias > 60) {
            throw new IllegalArgumentException("Peça entre 1 e 60 dias de cronograma.");
        }
        Contexto ctx = contexto(usuarioId);
        List<Dia> simulacao = simular(ctx, HORIZONTE_PREVISAO);
        LocalDate previsao = previsaoConclusao(simulacao, ctx.pendentes().size());
        List<DiaView> views = simulacao.subList(0, dias).stream().map(PlanoEstudoService::diaView).toList();
        return new CronogramaView(ctx.view(), views, ctx.pendentes().size(), previsao);
    }

    @Transactional(readOnly = true)
    public HojeView hoje(Long usuarioId) {
        Contexto ctx = contexto(usuarioId);
        List<Dia> simulacao = simular(ctx, 7);
        Dia hoje = simulacao.get(0);
        List<TarefaView> tarefas = new ArrayList<>(ctx.concluidasHoje());
        hoje.tarefas().forEach(t -> tarefas.add(tarefaView(t, false)));
        int atrasadas = (int) ctx.revisoesPendentes().stream()
                .filter(r -> r.devidaEm().isBefore(ctx.data())).count();
        List<DiaView> proximos = simulacao.subList(1, simulacao.size()).stream()
                .map(PlanoEstudoService::diaView).toList();
        return new HojeView(ctx.view(), ctx.data(), ctx.plano().minutos(ctx.data().getDayOfWeek()),
                ctx.minutosFeitos(), tarefas, atrasadas, proximos);
    }

    /** Conclui o bloco de teoria de um topico: marca estudado, agenda revisoes e avanca o ciclo. */
    @Transactional
    public ProgressoView concluirTopico(Long usuarioId, String chave) {
        PlanoEstudo plano = exigirPlano(usuarioId);
        Edital edital = editais.findById(plano.getEditalId()).orElseThrow();
        ProgressoView v = editalService.marcar(usuarioId, edital.getCertame(), chave, "ESTUDADO");
        if (plano.getModo() == PlanoEstudo.Modo.CICLO) {
            plano.setCicloPosicao(plano.getCicloPosicao() + 1);
            planos.save(plano);
        }
        return v;
    }

    @Transactional
    public void concluirRevisao(Long usuarioId, Long revisaoId) {
        revisoes.concluir(usuarioId, revisaoId);
    }

    @Transactional
    public void registrarSessao(Long usuarioId, SessaoRequest r) {
        if (r == null || r.duracaoSegundos() <= 0 || r.duracaoSegundos() > 6 * 3600) {
            throw new IllegalArgumentException("Duração da sessão inválida (até 6 horas).");
        }
        String tipo = r.tipo() == null || r.tipo().isBlank() ? null : r.tipo().trim().toUpperCase(Locale.ROOT);
        if (tipo != null && !TIPOS_SESSAO.contains(tipo)) {
            throw new IllegalArgumentException("Tipo de sessão inválido.");
        }
        if (r.chave() != null && !r.chave().isBlank() && !ChaveTopico.valida(r.chave())) {
            throw new IllegalArgumentException("Tópico inválido.");
        }
        String materia = r.materia() == null || r.materia().isBlank() ? null : r.materia().trim();
        if (materia != null && materia.length() > 60) {
            throw new IllegalArgumentException("Matéria inválida.");
        }
        SessaoEstudo s = new SessaoEstudo();
        s.setUsuarioId(usuarioId);
        s.setMateria(materia);
        s.setDuracaoSegundos(r.duracaoSegundos());
        s.setTipo(tipo);
        planos.findByUsuarioId(usuarioId).ifPresent(p -> s.setEditalId(p.getEditalId()));
        s.setChave(r.chave() == null || r.chave().isBlank() ? null : r.chave());
        s.setCriadaEm(Instant.now(relogio));
        sessoes.save(s);
    }

    // ------------------------------------------------------------------ internos

    record Contexto(PlanoEstudo plano, Edital edital, PlanoView view, LocalDate data,
                    List<MotorCronograma.TopicoPendente> pendentes, List<MotorCronograma.RevisaoPendente> revisoesPendentes,
                    Map<String, Double> pesos, int minutosFeitos, String ultimaMateria, List<TarefaView> concluidasHoje) {
    }

    PlanoEstudo exigirPlano(Long usuarioId) {
        return planos.findByUsuarioId(usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Você ainda não montou um plano de estudos."));
    }

    Contexto contexto(Long usuarioId) {
        PlanoEstudo plano = exigirPlano(usuarioId);
        Edital edital = editais.findById(plano.getEditalId()).orElseThrow();
        List<EditalTopico> ativos = topicos.findByEditalIdAndAtivoTrueOrderByOrdemAsc(edital.getId());
        LocalDate hoje = LocalDate.now(relogio);

        Map<String, ProgressoTopico> prog = new HashMap<>();
        progresso.findByUsuarioIdAndEditalId(usuarioId, edital.getId()).forEach(p -> prog.put(p.getChave(), p));
        Map<String, EditalTopico> porChave = new HashMap<>();
        ativos.forEach(t -> porChave.put(t.getChave(), t));

        // pendentes: na ordem do edital, com os "estudando" na frente de cada materia
        List<MotorCronograma.TopicoPendente> estudando = new ArrayList<>();
        List<MotorCronograma.TopicoPendente> restantes = new ArrayList<>();
        for (EditalTopico t : ativos) {
            ProgressoTopico p = prog.get(t.getChave());
            if (p != null && p.getStatus() == ProgressoTopico.Status.ESTUDADO) {
                continue;
            }
            var tp = new MotorCronograma.TopicoPendente(t.getChave(), t.getMateria(), t.getNome(), t.getAssunto(),
                    t.getQuestoes());
            (p != null && p.getStatus() == ProgressoTopico.Status.ESTUDANDO ? estudando : restantes).add(tp);
        }
        List<MotorCronograma.TopicoPendente> pendentes = new ArrayList<>(estudando);
        pendentes.addAll(restantes);

        List<MotorCronograma.RevisaoPendente> pendRev = new ArrayList<>();
        for (RevisaoAgendada r : revisoes.pendentes(usuarioId, edital.getId())) {
            EditalTopico t = porChave.get(r.getChave());
            if (t != null) {
                pendRev.add(new MotorCronograma.RevisaoPendente(r.getId(), r.getChave(), t.getMateria(), t.getNome(),
                        t.getAssunto(), r.getEtapa(), r.getDevidaEm()));
            }
        }

        Map<String, Integer> dificuldade = new HashMap<>();
        planoMaterias.findByPlanoId(plano.getId()).forEach(m -> dificuldade.put(m.getMateria(), m.getDificuldade()));
        Map<String, Double> pesos = new LinkedHashMap<>();
        for (EditalTopico t : ativos) {
            pesos.putIfAbsent(t.getMateria(),
                    t.getPeso() * MotorCronograma.fatorDificuldade(dificuldade.getOrDefault(t.getMateria(), 2)));
        }

        // o que ja foi feito hoje: topicos estudados, revisoes concluidas e tempo de sessao
        Instant inicioDia = hoje.atStartOfDay(relogio.getZone()).toInstant();
        Map<String, Long> respondidasHoje = new HashMap<>();
        if (attempts != null) {
            for (var st : attempts.findAssuntoStatsDesde(usuarioId, inicioDia)) {
                respondidasHoje.merge(ChaveTopico.de(st.getMateria(), st.getAssunto()), st.getRespondidas(), Long::sum);
            }
        }
        List<TarefaView> concluidas = new ArrayList<>();
        String ultima = null;
        int estimado = 0;
        for (ProgressoTopico p : prog.values()) {
            if (p.getStatus() == ProgressoTopico.Status.ESTUDADO && hoje.equals(p.getEstudadoEm())) {
                EditalTopico t = porChave.get(p.getChave());
                if (t != null) {
                    // o bloco do topico: teoria concluida + as questoes dele, que continuam a fazer
                    int teoria = (int) Math.round(plano.getBlocoMinutos() * 0.6);
                    int minQuestoes = plano.getBlocoMinutos() - teoria;
                    int quantidade = Math.min(t.getQuestoes(), Math.max(5, Math.min(30, minQuestoes / 3)));
                    concluidas.add(new TarefaView("T:" + t.getChave(), "TEORIA", t.getMateria(), t.getChave(),
                            t.getAssunto(), t.getNome(), teoria, 0, null, true));
                    boolean questoesFeitas = respondidasHoje.getOrDefault(t.getChave(), 0L) >= quantidade;
                    if (quantidade > 0) {
                        concluidas.add(new TarefaView("Q:" + t.getChave(), "QUESTOES", t.getMateria(), t.getChave(),
                                t.getAssunto(), quantidade + " questões: " + t.getNome(), minQuestoes, quantidade,
                                null, questoesFeitas));
                    }
                    estimado += teoria + (questoesFeitas ? minQuestoes : 0);
                    ultima = t.getMateria();
                }
            }
        }
        for (RevisaoAgendada r : revisoes.feitas(usuarioId, edital.getId())) {
            if (r.getFeitaEm() != null && hoje.equals(LocalDate.ofInstant(r.getFeitaEm(), relogio.getZone()))) {
                EditalTopico t = porChave.get(r.getChave());
                concluidas.add(new TarefaView("R:" + r.getId(), "REVISAO", t == null ? null : t.getMateria(),
                        r.getChave(), t == null ? null : t.getAssunto(), "Revisão " + MotorCronograma.rotuloEtapa(r.getEtapa()) + ": "
                        + (t == null ? r.getChave() : t.getNome()), MotorCronograma.MINUTOS_REVISAO, 0, r.getId(), true));
                estimado += MotorCronograma.MINUTOS_REVISAO;
            }
        }
        int minutosSessoes = sessoes.findByUsuarioIdAndCriadaEmGreaterThanEqual(usuarioId, inicioDia).stream()
                .mapToInt(SessaoEstudo::getDuracaoSegundos).sum() / 60;
        int feitos = Math.max(estimado, minutosSessoes);

        return new Contexto(plano, edital, view(plano, edital, ativos), hoje, pendentes, pendRev, pesos, feitos,
                ultima, concluidas);
    }

    List<Dia> simular(Contexto ctx, int dias) {
        MotorCronograma.SeletorMateria seletor = ctx.plano().getModo() == PlanoEstudo.Modo.CICLO && !ctx.pesos().isEmpty()
                ? new MotorCronograma.Ciclo(MotorCronograma.Ciclo.montar(ctx.pesos()), ctx.plano().getCicloPosicao())
                : new MotorCronograma.RodizioPonderado(ctx.pesos());
        var entrada = new MotorCronograma.Entrada(ctx.plano().minutosSemana(), ctx.plano().getBlocoMinutos(),
                ctx.pendentes(), ctx.revisoesPendentes(), ctx.data(), dias, ctx.minutosFeitos(), ctx.ultimaMateria());
        return MotorCronograma.gerar(entrada, seletor);
    }

    static LocalDate previsaoConclusao(List<Dia> dias, int pendentes) {
        if (pendentes == 0) {
            return null;
        }
        int vistos = 0;
        for (Dia d : dias) {
            vistos += (int) d.tarefas().stream().filter(t -> t.tipo() == MotorCronograma.Tipo.TEORIA).count();
            if (vistos >= pendentes) {
                return d.data();
            }
        }
        return null;
    }

    PlanoView view(PlanoEstudo p, Edital e, List<EditalTopico> ativos) {
        Map<String, Integer> dif = new LinkedHashMap<>();
        Map<String, Double> pesos = new LinkedHashMap<>();
        Map<String, Integer> declaradas = new HashMap<>();
        if (p.getId() != null) {
            planoMaterias.findByPlanoId(p.getId()).forEach(m -> declaradas.put(m.getMateria(), m.getDificuldade()));
        }
        for (EditalTopico t : ativos) {
            if (!dif.containsKey(t.getMateria())) {
                int d = declaradas.getOrDefault(t.getMateria(), 2);
                dif.put(t.getMateria(), d);
                pesos.put(t.getMateria(), t.getPeso() * MotorCronograma.fatorDificuldade(d));
            }
        }
        int[] m = p.minutosSemana();
        List<String> ciclo = p.getModo() == PlanoEstudo.Modo.CICLO && !pesos.isEmpty()
                ? MotorCronograma.Ciclo.montar(pesos) : List.of();
        return new PlanoView(e.getCertame(), e.getTitulo(), p.getModo().name(),
                Arrays.stream(m).boxed().toList(), p.getBlocoMinutos(), dif, p.isLembreteEmail(),
                Arrays.stream(m).sum(), ciclo, ciclo.isEmpty() ? 0 : Math.floorMod(p.getCicloPosicao(), ciclo.size()));
    }

    static DiaView diaView(Dia d) {
        return new DiaView(d.data(), d.minutosDisponiveis(), d.minutosPlanejados(),
                d.tarefas().stream().map(t -> tarefaView(t, false)).toList());
    }

    static TarefaView tarefaView(Tarefa t, boolean concluida) {
        String id = switch (t.tipo()) {
            case REVISAO -> t.revisaoId() != null ? "R:" + t.revisaoId() : "RS:" + t.chave() + ":" + t.etapa();
            case TEORIA -> "T:" + t.chave();
            case QUESTOES -> t.chave() == null ? "M:" + t.minutos() : "Q:" + t.chave();
        };
        return new TarefaView(id, t.tipo().name(), t.materia(), t.chave(), t.assunto(), t.titulo(), t.minutos(), t.questoes(),
                t.revisaoId(), concluida);
    }
}
