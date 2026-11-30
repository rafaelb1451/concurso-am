package com.concurso.service;

import com.concurso.domain.Assinatura;
import com.concurso.domain.Plano;
import com.concurso.domain.StatusAssinatura;
import com.concurso.repo.AssinaturaRepository;
import com.concurso.repo.PlanoRepository;
import com.concurso.repo.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/**
 * E-mails de cobrança ao aluno.
 *
 * <ul>
 *   <li>Pagamento confirmado e pagamento em atraso: disparados pelo webhook, enviados depois do
 *   commit. Falha de SMTP só vai para o log — nunca desfaz a liberação do plano.</li>
 *   <li>Acesso terminando: uma varredura diária avisa, {@value #DIAS_AVISO} dias antes, quem pagou
 *   por Pix (sem renovação automática) ou cancelou a renovação. Um aviso por período.</li>
 * </ul>
 */
@Service
public class AvisosCobrancaService {

    private static final Logger log = LoggerFactory.getLogger(AvisosCobrancaService.class);
    static final int DIAS_AVISO = 3;
    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final EmailService email;
    private final UsuarioRepository usuarios;
    private final AssinaturaRepository assinaturas;
    private final PlanoRepository planos;

    public AvisosCobrancaService(EmailService email, UsuarioRepository usuarios,
                                 AssinaturaRepository assinaturas, PlanoRepository planos) {
        this.email = email;
        this.usuarios = usuarios;
        this.assinaturas = assinaturas;
        this.planos = planos;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void aoAvisar(AvisoCobranca aviso) {
        enviar(aviso);
    }

    /** Todo dia às 9h (Manaus fica 1h atrás de Brasília): avisa quem perde o acesso em breve. */
    @Scheduled(cron = "0 0 9 * * *", zone = "America/Sao_Paulo")
    @Transactional
    public int avisarAcessosTerminando() {
        Instant agora = Instant.now();
        Instant limite = agora.plus(DIAS_AVISO, ChronoUnit.DAYS);
        int enviados = 0;
        for (Assinatura a : assinaturas.findByStatusInAndPeriodoFimBetweenAndAvisoRenovacaoEmIsNull(
                java.util.List.of(StatusAssinatura.ATIVA, StatusAssinatura.CANCELADA), agora, limite)) {
            boolean renovaSozinha = a.getStatus() == StatusAssinatura.ATIVA && !a.isCancelaNoFim()
                    && a.getGatewaySubscriptionId() != null && !a.getGatewaySubscriptionId().isBlank();
            if (renovaSozinha || temOutraLiberandoDepois(a)) {
                continue;
            }
            a.setAvisoRenovacaoEm(agora);
            assinaturas.save(a);
            String plano = planos.findById(a.getPlanoId()).map(Plano::getNome).orElse("seu plano");
            if (enviar(new AvisoCobranca(a.getUsuarioId(), AvisoCobranca.Tipo.ACESSO_TERMINANDO,
                    plano, a.getPeriodoFim()))) {
                enviados++;
            }
        }
        if (enviados > 0) {
            log.info("Avisos de acesso terminando enviados: {}", enviados);
        }
        return enviados;
    }

    /** Já renovou (outra assinatura vale bem além desta): não avisa. */
    private boolean temOutraLiberandoDepois(Assinatura a) {
        Instant alem = a.getPeriodoFim().plus(DIAS_AVISO, ChronoUnit.DAYS);
        return assinaturas.findByUsuarioIdOrderByCriadaEmDesc(a.getUsuarioId()).stream()
                .anyMatch(o -> !o.getId().equals(a.getId()) && o.liberaPro()
                        && (o.getPeriodoFim() == null || o.getPeriodoFim().isAfter(alem)));
    }

    private boolean enviar(AvisoCobranca aviso) {
        var usuario = usuarios.findById(aviso.usuarioId()).orElse(null);
        if (usuario == null) {
            return false;
        }
        String ate = aviso.periodoFim() == null ? "" : aviso.periodoFim().atZone(FUSO).format(DATA);
        String assunto;
        String texto;
        switch (aviso.tipo()) {
            case PAGAMENTO_CONFIRMADO -> {
                assunto = "Pagamento confirmado";
                texto = "Recebemos o seu pagamento e o plano " + aviso.plano() + " está liberado"
                        + (ate.isEmpty() ? "." : " até " + ate + ".") + " Bons estudos!";
            }
            case PAGAMENTO_EM_ATRASO -> {
                assunto = "Não conseguimos renovar sua assinatura";
                texto = "A cobrança do plano " + aviso.plano() + " não foi aprovada. Seu acesso "
                        + "continua por alguns dias; confira o cartão no Asaas ou assine de novo "
                        + "na tela de Planos para não perder o acesso.";
            }
            default -> {
                assunto = "Seu acesso termina em " + DIAS_AVISO + " dias";
                texto = "O plano " + aviso.plano() + " vale até " + ate + " e não renova sozinho. "
                        + "Para continuar estudando sem interrupção, renove na tela de Planos — "
                        + "os dias que faltam são somados ao novo período.";
            }
        }
        try {
            email.avisoCobranca(usuario.getEmail(), usuario.getNome(), assunto, texto);
            return true;
        } catch (RuntimeException e) {
            log.warn("Aviso de cobranca {} ao usuario {} nao enviado: {}",
                    aviso.tipo(), aviso.usuarioId(), e.getMessage());
            return false;
        }
    }
}
