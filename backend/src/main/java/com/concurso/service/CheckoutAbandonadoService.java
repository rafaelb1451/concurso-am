package com.concurso.service;

import com.concurso.domain.Assinatura;
import com.concurso.domain.StatusAssinatura;
import com.concurso.domain.Usuario;
import com.concurso.repo.AssinaturaRepository;
import com.concurso.repo.PlanoRepository;
import com.concurso.repo.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * E-mail único para quem abriu o checkout e não pagou.
 *
 * <p>Regra: assinatura {@code PENDENTE} criada entre 24 h e 72 h atrás (gateway real, não concessão
 * manual), aluno com e-mail confirmado, sem plano pago ativo e sem ter recebido este aviso nos
 * últimos 30 dias. Roda de hora em hora, só entre 9h e 20h de Brasília (ninguém recebe cobrança de
 * madrugada). Marca {@code lembrete_checkout_em} em todas as pendências do aluno para não repetir.</p>
 */
@Service
public class CheckoutAbandonadoService {

    private static final Logger log = LoggerFactory.getLogger(CheckoutAbandonadoService.class);
    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    private final AssinaturaRepository assinaturas;
    private final UsuarioRepository usuarios;
    private final PlanoRepository planos;
    private final EmailService email;
    private final Clock relogio;

    @Value("${concurso.checkout.lembrete.habilitado:true}")
    private boolean habilitado = true;

    public CheckoutAbandonadoService(AssinaturaRepository assinaturas, UsuarioRepository usuarios,
                                     PlanoRepository planos, EmailService email, Clock relogio) {
        this.assinaturas = assinaturas;
        this.usuarios = usuarios;
        this.planos = planos;
        this.email = email;
        this.relogio = relogio;
    }

    @Scheduled(cron = "0 15 * * * *", zone = "America/Sao_Paulo")
    public void executarAgendado() {
        int hora = ZonedDateTime.now(relogio).withZoneSameInstant(FUSO).getHour();
        if (habilitado && email.configurado() && hora >= 9 && hora <= 20) {
            enviarLembretes();
        }
    }

    /** @return quantos e-mails foram enviados */
    @Transactional
    public int enviarLembretes() {
        Instant agora = relogio.instant();
        List<Assinatura> candidatas = assinaturas.pendentesSemLembrete(
                agora.minus(Duration.ofHours(72)), agora.minus(Duration.ofHours(24)));
        Set<Long> vistos = new HashSet<>();
        int enviados = 0;
        for (Assinatura a : candidatas) {
            if (!vistos.add(a.getUsuarioId())) {
                continue;
            }
            List<Assinatura> doAluno = assinaturas.findByUsuarioIdOrderByCriadaEmDesc(a.getUsuarioId());
            boolean pagou = doAluno.stream().anyMatch(x -> x.liberaPro() || x.getStatus() == StatusAssinatura.ATIVA);
            boolean lembradoHaPouco = doAluno.stream().anyMatch(x -> x.getLembreteCheckoutEm() != null
                    && x.getLembreteCheckoutEm().isAfter(agora.minus(Duration.ofDays(30))));
            Usuario u = usuarios.findById(a.getUsuarioId()).orElse(null);
            if (pagou || lembradoHaPouco || u == null || !u.isEmailVerificado()) {
                continue;
            }
            String plano = planos.findById(a.getPlanoId()).map(p -> p.getNome()).orElse("pago");
            try {
                email.checkoutAbandonado(u.getEmail(), u.getNome(), plano);
            } catch (RuntimeException e) {
                log.warn("Checkout abandonado: falha ao avisar o usuário {} (tenta de novo na próxima hora).",
                        u.getId());
                continue;
            }
            for (Assinatura x : doAluno) {
                if (x.getStatus() == StatusAssinatura.PENDENTE && x.getLembreteCheckoutEm() == null) {
                    x.setLembreteCheckoutEm(agora);
                    assinaturas.save(x);
                }
            }
            enviados++;
        }
        if (enviados > 0) {
            log.info("Checkout abandonado: {} aviso(s) enviado(s).", enviados);
        }
        return enviados;
    }
}
