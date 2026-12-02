package com.concurso.service.planejamento;

import com.concurso.domain.Edital;
import com.concurso.domain.PlanoEstudo;
import com.concurso.domain.Usuario;
import com.concurso.repo.EditalRepository;
import com.concurso.repo.PlanoEstudoRepository;
import com.concurso.repo.UsuarioRepository;
import com.concurso.service.EmailService;
import com.concurso.web.DtosPlanejamento.HojeView;
import com.concurso.web.DtosPlanejamento.TarefaView;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Lembrete diario por e-mail (7h, horario de Brasilia) para quem ativou a opcao no plano: tarefas
 * do dia, revisoes atrasadas e prazo de inscricao do edital terminando em ate 3 dias. Idempotente
 * por dia ({@code ultimo_lembrete}); falha de SMTP de um aluno nao impede os demais.
 */
@Service
public class LembreteEstudoService {

    private static final Logger log = LoggerFactory.getLogger(LembreteEstudoService.class);

    private final PlanoEstudoRepository planos;
    private final UsuarioRepository usuarios;
    private final EditalRepository editais;
    private final PlanoEstudoService planoService;
    private final EmailService email;
    private final Clock relogio;

    @Value("${concurso.lembretes.habilitado:true}")
    private boolean habilitado = true;

    public LembreteEstudoService(PlanoEstudoRepository planos, UsuarioRepository usuarios, EditalRepository editais,
                                 PlanoEstudoService planoService, EmailService email, Clock relogio) {
        this.planos = planos;
        this.usuarios = usuarios;
        this.editais = editais;
        this.planoService = planoService;
        this.email = email;
        this.relogio = relogio;
    }

    @Scheduled(cron = "${concurso.lembretes.cron:0 0 7 * * *}", zone = "America/Sao_Paulo")
    public void executarAgendado() {
        if (habilitado && email.configurado()) {
            enviarLembretes();
        }
    }

    /** @return quantos lembretes foram enviados */
    public int enviarLembretes() {
        LocalDate hoje = LocalDate.now(relogio);
        int enviados = 0;
        for (PlanoEstudo plano : planos.findByLembreteEmailTrue()) {
            if (hoje.equals(plano.getUltimoLembrete())) {
                continue;
            }
            try {
                Usuario u = usuarios.findById(plano.getUsuarioId()).orElse(null);
                if (u == null || !u.isEmailVerificado()) {
                    continue;
                }
                String texto = montarTexto(plano, hoje);
                if (texto == null) {
                    continue;
                }
                email.lembreteEstudo(u.getEmail(), u.getNome(), "Aqui está o seu plano para hoje.", texto);
                plano.setUltimoLembrete(hoje);
                planos.save(plano);
                enviados++;
            } catch (RuntimeException ex) {
                log.warn("Lembrete de estudo nao enviado (plano {}): {}", plano.getId(), ex.getMessage());
            }
        }
        if (enviados > 0) {
            log.info("Lembretes de estudo enviados: {}", enviados);
        }
        return enviados;
    }

    /** Texto do lembrete; nulo quando nao ha nada a lembrar (dia sem estudo e sem pendencia). */
    String montarTexto(PlanoEstudo plano, LocalDate hoje) {
        HojeView h = planoService.hoje(plano.getUsuarioId());
        List<TarefaView> abertas = h.tarefas().stream().filter(t -> !t.concluida()).toList();
        StringBuilder sb = new StringBuilder();
        if (!abertas.isEmpty()) {
            int minutos = abertas.stream().mapToInt(TarefaView::minutos).sum();
            sb.append(abertas.size()).append(" tarefa(s), cerca de ").append(minutos).append(" minutos: ");
            sb.append(String.join("; ", abertas.stream().limit(4).map(TarefaView::titulo).toList()));
            if (abertas.size() > 4) {
                sb.append("; e mais ").append(abertas.size() - 4);
            }
            sb.append(". ");
        }
        if (h.revisoesAtrasadas() > 0) {
            sb.append("Você tem ").append(h.revisoesAtrasadas()).append(" revisão(ões) atrasada(s). ");
        }
        Edital e = editais.findById(plano.getEditalId()).orElse(null);
        if (e != null && e.situacaoEm(hoje) == Edital.Situacao.ABERTO && e.getInscricoesFim() != null) {
            long dias = ChronoUnit.DAYS.between(hoje, e.getInscricoesFim());
            if (dias >= 0 && dias <= 3) {
                sb.append("As inscrições de ").append(e.getCertame()).append(" terminam ")
                        .append(dias == 0 ? "hoje" : "em " + dias + " dia(s)").append(". ");
            }
        }
        return sb.isEmpty() ? null : sb.toString().trim();
    }
}
