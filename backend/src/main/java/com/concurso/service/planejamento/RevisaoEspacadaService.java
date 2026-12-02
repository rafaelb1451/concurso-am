package com.concurso.service.planejamento;

import com.concurso.domain.RevisaoAgendada;
import com.concurso.repo.RevisaoAgendadaRepository;
import com.concurso.service.RecursoNaoEncontradoException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Revisao espacada: ao estudar um topico, agenda revisoes em 1, 7 e 30 dias
 * ({@link MotorCronograma#ETAPAS_REVISAO}). Estudar de novo reprograma as que ainda nao foram feitas.
 */
@Service
public class RevisaoEspacadaService {

    private final RevisaoAgendadaRepository revisoes;
    private final Clock relogio;

    public RevisaoEspacadaService(RevisaoAgendadaRepository revisoes, Clock relogio) {
        this.revisoes = revisoes;
        this.relogio = relogio;
    }

    /** Agenda (ou reprograma) as revisoes do topico a partir da data do estudo. */
    @Transactional
    public int agendar(Long usuarioId, Long editalId, String chave, LocalDate estudadoEm) {
        List<RevisaoAgendada> existentes = revisoes.findByUsuarioIdAndEditalIdAndChave(usuarioId, editalId, chave);
        int agendadas = 0;
        for (int etapa : MotorCronograma.ETAPAS_REVISAO) {
            RevisaoAgendada r = existentes.stream().filter(x -> x.getEtapa() == etapa).findFirst().orElse(null);
            if (r == null) {
                revisoes.save(new RevisaoAgendada(usuarioId, editalId, chave, etapa, estudadoEm.plusDays(etapa)));
                agendadas++;
            } else if (r.getFeitaEm() == null) {
                r.setDevidaEm(estudadoEm.plusDays(etapa));
                revisoes.save(r);
                agendadas++;
            } else {
                // ja feita em um ciclo anterior: estudar de novo reabre a revisao
                r.setFeitaEm(null);
                r.setDevidaEm(estudadoEm.plusDays(etapa));
                revisoes.save(r);
                agendadas++;
            }
        }
        return agendadas;
    }

    /** Topico voltou a "nao estudado": revisoes ainda nao feitas deixam de fazer sentido. */
    @Transactional
    public void cancelarPendentes(Long usuarioId, Long editalId, String chave) {
        List<RevisaoAgendada> pendentes = revisoes.findByUsuarioIdAndEditalIdAndChave(usuarioId, editalId, chave)
                .stream().filter(r -> r.getFeitaEm() == null).toList();
        revisoes.deleteAll(pendentes);
    }

    @Transactional
    public RevisaoAgendada concluir(Long usuarioId, Long revisaoId) {
        RevisaoAgendada r = revisoes.findByIdAndUsuarioId(revisaoId, usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Revisão não encontrada."));
        if (r.getFeitaEm() == null) {
            r.setFeitaEm(Instant.now(relogio));
            revisoes.save(r);
        }
        return r;
    }

    @Transactional(readOnly = true)
    public List<RevisaoAgendada> pendentes(Long usuarioId, Long editalId) {
        return revisoes.findByUsuarioIdAndEditalIdAndFeitaEmIsNullOrderByDevidaEmAsc(usuarioId, editalId);
    }

    @Transactional(readOnly = true)
    public List<RevisaoAgendada> feitas(Long usuarioId, Long editalId) {
        return revisoes.findByUsuarioIdAndEditalIdAndFeitaEmNotNull(usuarioId, editalId);
    }
}
