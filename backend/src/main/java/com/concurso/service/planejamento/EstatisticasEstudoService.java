package com.concurso.service.planejamento;

import com.concurso.domain.Attempt;
import com.concurso.domain.Edital;
import com.concurso.domain.EditalTopico;
import com.concurso.domain.PlanoEstudo;
import com.concurso.domain.ProgressoTopico;
import com.concurso.domain.SessaoEstudo;
import com.concurso.repo.AttemptRepository;
import com.concurso.repo.EditalRepository;
import com.concurso.repo.EditalTopicoRepository;
import com.concurso.repo.PlanoEstudoRepository;
import com.concurso.repo.ProgressoTopicoRepository;
import com.concurso.repo.SessaoEstudoRepository;
import com.concurso.service.RecursoNaoEncontradoException;
import com.concurso.web.DtosPlanejamento.AvancoMateria;
import com.concurso.web.DtosPlanejamento.DiaConstancia;
import com.concurso.web.DtosPlanejamento.EstatisticasView;
import com.concurso.web.DtosPlanejamento.TopicoDesempenho;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Estatisticas do plano: avanco no edital (topicos estudados), desempenho por materia e topico
 * (respostas no banco) e constancia (sequencia de dias, horas e meta semanal).
 */
@Service
public class EstatisticasEstudoService {

    /** Topico so' entra em "fortes"/"fracos" com respostas suficientes para nao ser acaso. */
    static final int MINIMO_RESPOSTAS = 5;

    private final PlanoEstudoRepository planos;
    private final EditalRepository editais;
    private final EditalTopicoRepository topicos;
    private final ProgressoTopicoRepository progresso;
    private final AttemptRepository attempts;
    private final SessaoEstudoRepository sessoes;
    private final RevisaoEspacadaService revisoes;
    private final EditalService editalService;
    private final Clock relogio;

    public EstatisticasEstudoService(PlanoEstudoRepository planos, EditalRepository editais,
                                     EditalTopicoRepository topicos, ProgressoTopicoRepository progresso,
                                     AttemptRepository attempts, SessaoEstudoRepository sessoes,
                                     RevisaoEspacadaService revisoes, EditalService editalService, Clock relogio) {
        this.planos = planos;
        this.editais = editais;
        this.topicos = topicos;
        this.progresso = progresso;
        this.attempts = attempts;
        this.sessoes = sessoes;
        this.revisoes = revisoes;
        this.editalService = editalService;
        this.relogio = relogio;
    }

    /** Estatisticas do edital informado ou, sem certame, do edital do plano ativo. */
    @Transactional(readOnly = true)
    public EstatisticasView calcular(Long usuarioId, String certame) {
        PlanoEstudo plano = planos.findByUsuarioId(usuarioId).orElse(null);
        Edital edital;
        if (certame != null && !certame.isBlank()) {
            edital = editalService.edital(certame);
        } else if (plano != null) {
            edital = editais.findById(plano.getEditalId()).orElseThrow();
        } else {
            throw new RecursoNaoEncontradoException("Escolha um edital ou monte seu plano de estudos.");
        }
        ZoneId zona = relogio.getZone();
        LocalDate hoje = LocalDate.now(relogio);

        // avanco + desempenho por topico
        List<EditalTopico> ativos = topicos.findByEditalIdAndAtivoTrueOrderByOrdemAsc(edital.getId());
        Set<String> estudados = new java.util.HashSet<>();
        for (ProgressoTopico p : progresso.findByUsuarioIdAndEditalId(usuarioId, edital.getId())) {
            if (p.getStatus() == ProgressoTopico.Status.ESTUDADO) {
                estudados.add(p.getChave());
            }
        }
        Map<String, long[]> porChave = new HashMap<>();
        for (var s : attempts.findAssuntoStats(usuarioId)) {
            long[] v = porChave.computeIfAbsent(ChaveTopico.de(s.getMateria(), s.getAssunto()), k -> new long[2]);
            v[0] += s.getRespondidas();
            v[1] += s.getAcertos();
        }
        Map<String, int[]> avanco = new LinkedHashMap<>();
        Map<String, long[]> desempenhoMateria = new LinkedHashMap<>();
        List<TopicoDesempenho> desempenhos = new ArrayList<>();
        for (EditalTopico t : ativos) {
            int[] a = avanco.computeIfAbsent(t.getMateria(), k -> new int[2]);
            a[0]++;
            if (estudados.contains(t.getChave())) {
                a[1]++;
            }
            long[] st = porChave.get(t.getChave());
            if (st != null) {
                long[] dm = desempenhoMateria.computeIfAbsent(t.getMateria(), k -> new long[2]);
                dm[0] += st[0];
                dm[1] += st[1];
                if (st[0] >= MINIMO_RESPOSTAS) {
                    desempenhos.add(new TopicoDesempenho(t.getMateria(), t.getNome(), st[0], st[1],
                            (int) Math.round(100.0 * st[1] / st[0])));
                }
            }
        }
        List<AvancoMateria> materias = new ArrayList<>();
        int total = 0;
        int feitos = 0;
        for (var e : avanco.entrySet()) {
            long[] dm = desempenhoMateria.getOrDefault(e.getKey(), new long[2]);
            materias.add(new AvancoMateria(e.getKey(), e.getValue()[0], e.getValue()[1],
                    EditalService.percentual(e.getValue()[1], e.getValue()[0]), dm[0], dm[1],
                    dm[0] == 0 ? null : (int) Math.round(100.0 * dm[1] / dm[0])));
            total += e.getValue()[0];
            feitos += e.getValue()[1];
        }
        List<TopicoDesempenho> fortes = desempenhos.stream()
                .sorted(Comparator.comparingInt(TopicoDesempenho::aproveitamento).reversed()
                        .thenComparing(Comparator.comparingLong(TopicoDesempenho::respondidas).reversed()))
                .limit(5).toList();
        List<TopicoDesempenho> fracos = desempenhos.stream()
                .sorted(Comparator.comparingInt(TopicoDesempenho::aproveitamento)
                        .thenComparing(Comparator.comparingLong(TopicoDesempenho::respondidas).reversed()))
                .limit(5).toList();

        // constancia: dias com sessao de estudo ou questao respondida
        Instant desde = hoje.minusDays(370).atStartOfDay(zona).toInstant();
        List<SessaoEstudo> lista = sessoes.findByUsuarioIdAndCriadaEmGreaterThanEqual(usuarioId, desde);
        List<Attempt> respostas = attempts.findByUsuarioIdAndCriadaEmGreaterThanEqual(usuarioId, desde);
        Map<LocalDate, int[]> porDia = new HashMap<>();
        Map<String, Long> porTipo = new LinkedHashMap<>();
        long segundosTotais = 0;
        for (SessaoEstudo s : lista) {
            LocalDate d = LocalDate.ofInstant(s.getCriadaEm(), zona);
            porDia.computeIfAbsent(d, k -> new int[2])[0] += s.getDuracaoSegundos();
            porTipo.merge(s.getTipo() == null ? "LIVRE" : s.getTipo(), (long) s.getDuracaoSegundos() / 60, Long::sum);
            segundosTotais += s.getDuracaoSegundos();
        }
        for (Attempt a : respostas) {
            porDia.computeIfAbsent(LocalDate.ofInstant(a.getCriadaEm(), zona), k -> new int[2])[1]++;
        }
        TreeSet<LocalDate> ativosDias = new TreeSet<>(porDia.keySet());
        int[] seq = sequencias(ativosDias, hoje);

        LocalDate segunda = hoje.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        int minutosSemana = 0;
        List<DiaConstancia> ultimos = new ArrayList<>();
        for (int i = 27; i >= 0; i--) {
            LocalDate d = hoje.minusDays(i);
            int[] v = porDia.getOrDefault(d, new int[2]);
            ultimos.add(new DiaConstancia(d, v[0] / 60, v[1]));
            if (!d.isBefore(segunda)) {
                minutosSemana += v[0] / 60;
            }
        }
        int meta = plano == null ? 0 : java.util.Arrays.stream(plano.minutosSemana()).sum();
        int revFeitas = revisoes.feitas(usuarioId, edital.getId()).size();
        int revPendentes = (int) revisoes.pendentes(usuarioId, edital.getId()).stream()
                .filter(r -> !r.getDevidaEm().isAfter(hoje)).count();

        return new EstatisticasView(edital.getCertame(), total, feitos, EditalService.percentual(feitos, total),
                materias, fortes, fracos, seq[0], seq[1], segundosTotais / 60, minutosSemana, meta, porTipo,
                ultimos, revFeitas, revPendentes);
    }

    /**
     * [sequencia atual, melhor sequencia] de dias consecutivos com estudo. A atual conta ate hoje
     * ou ontem (o dia de hoje ainda nao terminou, nao zera a sequencia de quem estuda a noite).
     */
    static int[] sequencias(TreeSet<LocalDate> dias, LocalDate hoje) {
        int melhor = 0;
        int corrente = 0;
        LocalDate anterior = null;
        for (LocalDate d : dias) {
            corrente = anterior != null && anterior.plusDays(1).equals(d) ? corrente + 1 : 1;
            melhor = Math.max(melhor, corrente);
            anterior = d;
        }
        int atual = 0;
        LocalDate cursor = dias.contains(hoje) ? hoje : hoje.minusDays(1);
        while (dias.contains(cursor)) {
            atual++;
            cursor = cursor.minusDays(1);
        }
        return new int[] {atual, melhor};
    }
}
