package com.concurso.service;

import com.concurso.domain.Assinatura;
import com.concurso.domain.AssinaturaCertame;
import com.concurso.domain.EventoPagamento;
import com.concurso.domain.Plano;
import com.concurso.domain.StatusAssinatura;
import com.concurso.integration.payment.PaymentGateway;
import com.concurso.repo.AssinaturaCertameRepository;
import com.concurso.repo.AssinaturaRepository;
import com.concurso.repo.EventoPagamentoRepository;
import com.concurso.repo.PlanoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

/**
 * Regras de assinatura: iniciar checkout, aplicar webhooks (idempotente) e cancelar.
 *
 * <p>Quem libera acesso é o <b>webhook</b>, nunca o retorno do navegador: o aluno pode fechar a
 * página antes de voltar, e o retorno da URL de sucesso é apenas informativo.</p>
 */
@Service
public class AssinaturaService {

    private static final Logger log = LoggerFactory.getLogger(AssinaturaService.class);

    /** Dias de acesso após uma falha de renovação antes de bloquear. */
    private static final int DIAS_CARENCIA = 5;

    /**
     * Folga no fim do período de assinatura recorrente (cartão). O Asaas cobra a renovação no
     * vencimento e a confirmação pode levar horas: sem folga o aluno perdia o acesso nesse meio.
     * Não acumula: cada renovação recalcula o fim a partir do próprio vencimento.
     */
    private static final int DIAS_FOLGA_RENOVACAO = 2;

    public enum ResultadoWebhook {
        PROCESSADO, DUPLICADO, IGNORADO
    }

    private final PaymentGateway gateway;
    private final PlanoRepository planos;
    private final AssinaturaRepository assinaturas;
    private final EventoPagamentoRepository eventos;
    private final AssinaturaCertameRepository certames;
    private final String urlApp;
    private final org.springframework.context.ApplicationEventPublisher eventosApp;

    public AssinaturaService(PaymentGateway gateway, PlanoRepository planos,
                            AssinaturaRepository assinaturas, EventoPagamentoRepository eventos,
                            AssinaturaCertameRepository certames,
                            @Value("${concurso.app.url:http://localhost:5173}") String urlApp,
                            org.springframework.context.ApplicationEventPublisher eventosApp) {
        this.gateway = gateway;
        this.planos = planos;
        this.assinaturas = assinaturas;
        this.eventos = eventos;
        this.certames = certames;
        this.urlApp = urlApp;
        this.eventosApp = eventosApp;
    }

    public boolean pagamentoConfigurado() {
        return gateway.configurado();
    }

    /** Validacao de autenticidade do webhook, exposta para o controller limitar apos validar. */
    public boolean webhookValido(PaymentGateway.WebhookRequest requisicao) {
        return gateway.webhookValido(requisicao);
    }

    /** Variante por token (usada pelo gateway Asaas). */
    public boolean webhookValido(String token) {
        return gateway.webhookValido(token);
    }

    /** Plano atual do aluno: o pago, se estiver liberado; senão FREE. */
    @Transactional(readOnly = true)
    public Plano planoEfetivo(Long usuarioId) {
        Optional<Assinatura> assinatura = vigente(usuarioId);
        if (assinatura.isPresent() && assinatura.get().liberaPro()) {
            Optional<Plano> pago = planos.findById(assinatura.get().getPlanoId());
            if (pago.isPresent()) {
                return pago.get();
            }
        }
        return planos.findByCodigo(Plano.FREE)
                .orElseThrow(() -> new IllegalStateException("Plano FREE nao cadastrado."));
    }

    public Optional<Assinatura> assinaturaAtual(Long usuarioId) {
        return vigente(usuarioId);
    }

    /**
     * Assinatura que vale hoje. Com uma linha por checkout podem coexistir varias
     * (ex.: anual pendente + mensal ativa); a vigente e' a que libera acesso por mais tempo.
     */
    Optional<Assinatura> vigente(Long usuarioId) {
        java.util.List<Assinatura> todas = assinaturas.findByUsuarioIdOrderByCriadaEmDesc(usuarioId);
        // Entre as que liberam, vale a que renova (ATIVA/EM_ATRASO) sobre a cancelada — numa troca
        // Básico → Plus a antiga fica CANCELADA com período restante e não pode "vencer" a nova.
        Optional<Assinatura> liberando = todas.stream()
                .filter(Assinatura::liberaPro)
                .max(java.util.Comparator
                        .comparing((Assinatura a) -> a.getStatus() != StatusAssinatura.CANCELADA)
                        .thenComparing(a -> a.getPeriodoFim() == null ? Instant.EPOCH : a.getPeriodoFim()));
        if (liberando.isPresent()) {
            return liberando;
        }
        return todas.stream()
                .filter(a -> a.getStatus() == StatusAssinatura.PENDENTE)
                .findFirst()
                .or(() -> todas.stream().findFirst());
    }

    /**
     * Cria o checkout hospedado para um plano pago e guarda a assinatura como PENDENTE.
     *
     * @param certamesPedidos certames escolhidos no checkout; validados pelo limite do plano
     * @return URL da página de pagamento
     */
    @Transactional
    public String iniciarCheckout(Long usuarioId, Long planoId, java.util.List<String> certamesPedidos,
                                  PaymentGateway.DadosCliente cliente, String metodo) {
        if (!gateway.configurado()) {
            throw new AuthException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Pagamento indisponivel no momento. Tente mais tarde.");
        }
        Plano plano = planos.findById(planoId)
                .orElseThrow(() -> new IllegalArgumentException("Plano inexistente."));
        if (!plano.pago() || !plano.isAtivo()) {
            throw new IllegalArgumentException("Este plano nao pode ser assinado.");
        }
        // Validacao server-side ANTES de criar a cobranca: quantidade e formato dos certames.
        java.util.List<String> escolhidos = RegrasCertame.validar(plano, certamesPedidos);
        exigirSemRecorrenciaDoMesmoPlano(usuarioId, planoId);

        String referencia = "usuario:" + usuarioId + ":plano:" + plano.getCodigo();
        PaymentGateway.CheckoutCriado checkout = gateway.criarCheckout(new PaymentGateway.DadosCheckout(
                cliente,
                plano.getCodigo(),
                plano.getNome(),
                plano.getValorCentavos(),
                plano.getCiclo(),
                referencia,
                urlApp + "/?assinatura=sucesso",
                urlApp + "/?assinatura=cancelado",
                metodo == null ? "CARTAO" : metodo));

        // Uma linha por checkout: reutilizar a PENDENTE fazia o webhook aplicar o plano
        // do checkout mais recente, nao o plano efetivamente pago (ver auditoria A-01).
        Assinatura assinatura = new Assinatura();
        assinatura.setUsuarioId(usuarioId);
        assinatura.setPlanoId(plano.getId());
        assinatura.setGateway(gateway.id());
        assinatura.setGatewayCheckoutId(checkout.id());
        assinatura.setStatus(StatusAssinatura.PENDENTE);
        assinaturas.save(assinatura);

        // A PENDENTE ja herda a escolha: quando o webhook ativar, o escopo ja esta definido.
        for (String concurso : escolhidos) {
            certames.save(new AssinaturaCertame(assinatura.getId(), concurso));
        }

        return checkout.url();
    }

    /**
     * Quem já tem cartão renovando o mesmo plano não abre outro checkout: o Asaas criaria uma
     * segunda assinatura e o aluno pagaria duas vezes por mês. Troca de plano (Básico → Plus),
     * renovação por Pix (sem recorrência) e assinatura já cancelada continuam permitidas.
     */
    private void exigirSemRecorrenciaDoMesmoPlano(Long usuarioId, Long planoId) {
        boolean jaRenova = assinaturas.findByUsuarioIdOrderByCriadaEmDesc(usuarioId).stream()
                .anyMatch(a -> planoId.equals(a.getPlanoId())
                        && a.getStatus() == StatusAssinatura.ATIVA
                        && !a.isCancelaNoFim()
                        && a.liberaPro()
                        && a.getGatewaySubscriptionId() != null
                        && !a.getGatewaySubscriptionId().isBlank());
        if (jaRenova) {
            throw new AuthException(HttpStatus.CONFLICT,
                    "Você já assina este plano com renovação automática no cartão. "
                            + "Não é preciso pagar de novo.");
        }
    }

    /**
     * Aplica um webhook do gateway.
     *
     * <p>Idempotência em duas camadas: consulta pelo id do evento e, se duas requisições
     * chegarem juntas, a restrição única de {@code (gateway, gateway_event_id)} barra a segunda.</p>
     */
    @Transactional
    public ResultadoWebhook processarWebhook(String token, String corpoBruto) {
        return processarWebhook(new PaymentGateway.WebhookRequest(token, null, null, corpoBruto));
    }

    @Transactional
    public ResultadoWebhook processarWebhook(PaymentGateway.WebhookRequest requisicao) {
        if (!gateway.webhookValido(requisicao)) {
            throw new AuthException(HttpStatus.UNAUTHORIZED, "Token de webhook invalido.");
        }

        String corpoBruto = requisicao.body();
        PaymentGateway.EventoWebhook evento;
        try {
            evento = gateway.traduzir(corpoBruto);
        } catch (IllegalArgumentException e) {
            // Veio do Asaas (token valido) mas nao entendemos. Responder erro faria o Asaas
            // reenviar o mesmo evento para sempre e, apos 15 falhas, PAUSAR a fila inteira —
            // nenhum pagamento seguinte liberaria acesso. Registra no log e confirma o recebimento.
            log.error("Webhook do gateway ignorado (formato inesperado): {}",
                    corpoBruto == null ? "" : corpoBruto.substring(0, Math.min(500, corpoBruto.length())));
            return ResultadoWebhook.IGNORADO;
        }
        if (eventos.findByGatewayAndGatewayEventId(gateway.id(), evento.id()).isPresent()) {
            log.info("Webhook {} repetido ({}); ignorando.", evento.tipo(), evento.id());
            return ResultadoWebhook.DUPLICADO;
        }

        Assinatura assinatura = localizar(evento);
        if (assinatura == null) {
            // evento de algo que nao e' nosso: registra para auditoria e nao aplica nada
            registrarEvento(evento, corpoBruto, null);
            return ResultadoWebhook.IGNORADO;
        }
        if (!valorConfere(assinatura, evento)) {
            // valor/moeda divergentes do plano: registra e nao libera acesso
            registrarEvento(evento, corpoBruto, assinatura.getUsuarioId());
            return ResultadoWebhook.IGNORADO;
        }

        aplicar(assinatura, evento);
        assinaturas.save(assinatura);
        registrarEvento(evento, corpoBruto, assinatura.getUsuarioId());
        return ResultadoWebhook.PROCESSADO;
    }

    private Assinatura localizar(PaymentGateway.EventoWebhook evento) {
        if (!evento.assinaturaId().isBlank()) {
            Optional<Assinatura> porId = assinaturas
                    .findByGatewayAndGatewaySubscriptionId(gateway.id(), evento.assinaturaId());
            if (porId.isPresent()) {
                return porId.get();
            }
        }
        if (!evento.checkoutId().isBlank()) {
            Optional<Assinatura> porCheckout = assinaturas
                    .findByGatewayAndGatewayCheckoutId(gateway.id(), evento.checkoutId());
            if (porCheckout.isPresent()) {
                return porCheckout.get();
            }
        }

        Referencia ref = referencia(evento.referenciaExterna());
        if (ref == null) {
            return null;
        }
        // Casa usuario E plano pagos: um pagamento de PRO_MENSAL nunca ativa PRO_ANUAL.
        Assinatura mesmaFamilia = null;
        for (Assinatura candidata : assinaturas.findByUsuarioIdOrderByCriadaEmDesc(ref.usuarioId())) {
            Plano plano = planos.findById(candidata.getPlanoId()).orElse(null);
            if (plano == null || !plano.getCodigo().equalsIgnoreCase(ref.planoCodigo())) {
                continue;
            }
            if (candidata.getStatus() == StatusAssinatura.PENDENTE) {
                return candidata;
            }
            if (mesmaFamilia == null) {
                mesmaFamilia = candidata;
            }
        }
        return mesmaFamilia;
    }

    /**
     * Confere o valor e a moeda do evento contra o preco do plano no banco.
     * Eventos sem valor informado ({@code -1}) sao aceitos para nao quebrar gateways
     * que nao enviam o montante em todos os tipos de notificacao.
     */
    private boolean valorConfere(Assinatura assinatura, PaymentGateway.EventoWebhook evento) {
        if (evento.valorCentavos() < 0) {
            return true;
        }
        if (evento.moeda() != null && !evento.moeda().isBlank()
                && !"BRL".equalsIgnoreCase(evento.moeda())) {
            log.warn("Webhook ignorado: moeda {} (esperado BRL).", evento.moeda());
            return false;
        }
        int esperado = planos.findById(assinatura.getPlanoId())
                .map(Plano::getValorCentavos)
                .orElse(-1);
        if (esperado != evento.valorCentavos()) {
            log.warn("Webhook ignorado: valor divergente para o plano {} (esperado {} centavos, recebido {}).",
                    assinatura.getPlanoId(), esperado, evento.valorCentavos());
            return false;
        }
        return true;
    }

    private void aplicar(Assinatura assinatura, PaymentGateway.EventoWebhook evento) {
        String tipo = evento.tipo();
        // O id da assinatura recorrente so' existe depois que o cartao e' cobrado. Sem guarda-lo,
        // "cancelar" nunca chegava ao Asaas e o cartao do aluno continuava sendo cobrado.
        if (!evento.assinaturaId().isBlank()
                && (assinatura.getGatewaySubscriptionId() == null
                    || assinatura.getGatewaySubscriptionId().isBlank())) {
            assinatura.setGatewaySubscriptionId(evento.assinaturaId());
        }
        if (evento.pago()) {
            Instant agora = Instant.now();
            boolean jaLiberava = assinatura.liberaPro() && assinatura.getPeriodoFim() != null;
            // O periodo e' contado a partir do vencimento da cobranca, nao do instante do webhook:
            // o Asaas manda PAYMENT_CONFIRMED, PAYMENT_RECEIVED (cartao: ~30 dias depois) e
            // CHECKOUT_PAID para a MESMA cobranca. Contar de "agora" em cada um dava meses gratis.
            Instant base = evento.vencimento();
            if (base == null || base.isBefore(agora.minus(40, ChronoUnit.DAYS))
                    || base.isAfter(agora.plus(40, ChronoUnit.DAYS))) {
                base = agora;
            }
            boolean novaAtivacao = assinatura.getStatus() == StatusAssinatura.PENDENTE
                    || !assinatura.getStatus().liberaPro();
            if (novaAtivacao) {
                // Renovou pelo Pix (ou reassinou) antes de acabar o período do mesmo plano:
                // os dias que faltavam não se perdem, o novo período começa depois deles.
                Instant restante = fimRestanteDoMesmoPlano(assinatura);
                if (restante != null && restante.isAfter(base)) {
                    base = restante;
                }
            }
            Instant novoFim = fimDoPeriodo(base, assinatura.getPlanoId());
            if (!evento.assinaturaId().isBlank()) {
                novoFim = novoFim.plus(DIAS_FOLGA_RENOVACAO, ChronoUnit.DAYS);
            }
            Instant fimAtual = assinatura.getPeriodoFim();
            if (!jaLiberava || fimAtual == null || novoFim.isAfter(fimAtual)) {
                assinatura.setPeriodoInicio(agora);
                assinatura.setPeriodoFim(jaLiberava && fimAtual != null && fimAtual.isAfter(novoFim)
                        ? fimAtual : novoFim);
            }
            boolean estavaEmAtraso = assinatura.getStatus() == StatusAssinatura.EM_ATRASO;
            assinatura.setStatus(StatusAssinatura.ATIVA);
            assinatura.setCarenciaFim(null);
            assinatura.setCancelaNoFim(false);
            assinatura.setAvisoRenovacaoEm(null);
            if (novaAtivacao) {
                substituirAnteriores(assinatura);
            }
            if (novaAtivacao || estavaEmAtraso) {
                avisar(assinatura, AvisoCobranca.Tipo.PAGAMENTO_CONFIRMADO);
            }
            return;
        }
        switch (tipo) {
            case "PAYMENT_OVERDUE" -> {
                // Pix/cartao de um checkout que nunca foi pago venceu: nao ha' periodo pago para
                // dar carencia. Antes isso virava EM_ATRASO e liberava 5 dias de PRO de graca.
                if (assinatura.getStatus() == StatusAssinatura.PENDENTE
                        || assinatura.getPeriodoFim() == null) {
                    assinatura.setStatus(StatusAssinatura.EXPIRADA);
                    return;
                }
                if (!assinatura.getStatus().liberaPro()) {
                    return;
                }
                boolean primeiroAviso = assinatura.getStatus() != StatusAssinatura.EM_ATRASO;
                assinatura.setStatus(StatusAssinatura.EM_ATRASO);
                Instant base = assinatura.getPeriodoFim() != null ? assinatura.getPeriodoFim() : Instant.now();
                assinatura.setCarenciaFim(base.plus(DIAS_CARENCIA, ChronoUnit.DAYS));
                if (primeiroAviso) {
                    avisar(assinatura, AvisoCobranca.Tipo.PAGAMENTO_EM_ATRASO);
                }
            }
            case "PAYMENT_REFUNDED", "PAYMENT_CHARGEBACK_REQUESTED", "PAYMENT_CHARGEBACK_DISPUTE" -> {
                // Estorno ou contestacao no cartao: corta o acesso na hora e para a renovacao —
                // sem isso o Asaas cobrava de novo no mes seguinte quem ja' pediu o dinheiro de volta.
                if (assinatura.getStatus() == StatusAssinatura.PENDENTE) {
                    assinatura.setStatus(StatusAssinatura.EXPIRADA);
                    return;
                }
                gateway.cancelarAssinatura(assinatura.getGatewaySubscriptionId());
                assinatura.setStatus(StatusAssinatura.EXPIRADA);
                assinatura.setCancelaNoFim(true);
                assinatura.setCarenciaFim(null);
                assinatura.setPeriodoFim(Instant.now());
                log.warn("Assinatura {} do usuario {} encerrada por {}.",
                        assinatura.getId(), assinatura.getUsuarioId(), tipo);
            }
            case "CHECKOUT_EXPIRED", "CHECKOUT_CANCELED" -> {
                // checkout abandonado: so' fecha a PENDENTE, nunca mexe em assinatura paga
                if (assinatura.getStatus() == StatusAssinatura.PENDENTE) {
                    assinatura.setStatus(StatusAssinatura.EXPIRADA);
                }
            }
            case "SUBSCRIPTION_DELETED", "SUBSCRIPTION_INACTIVATED" -> {
                // PENDENTE nunca pagou: cancelar nao pode virar "acesso ate o fim do periodo"
                assinatura.setStatus(assinatura.getStatus() == StatusAssinatura.PENDENTE
                        ? StatusAssinatura.EXPIRADA : StatusAssinatura.CANCELADA);
                assinatura.setCancelaNoFim(true);
            }
            case "PAYMENT_EXPIRED" -> {
                assinatura.setStatus(StatusAssinatura.EXPIRADA);
                assinatura.setCancelaNoFim(true);
            }
            default -> {
                // eventos sem efeito de acesso (ex.: SUBSCRIPTION_CREATED)
            }
        }
    }

    /**
     * Troca de plano (ex.: Básico → Plus): quando a assinatura nova é paga, as anteriores que
     * ainda liberavam acesso deixam de renovar. Sem isso o aluno era cobrado pelos dois planos
     * todo mês. O acesso já pago das antigas é preservado até o fim do período.
     */
    private void substituirAnteriores(Assinatura nova) {
        for (Assinatura antiga : assinaturas.findByUsuarioIdOrderByCriadaEmDesc(nova.getUsuarioId())) {
            if (antiga == nova || (nova.getId() != null && nova.getId().equals(antiga.getId()))) {
                continue;
            }
            if (antiga.getStatus() == StatusAssinatura.PENDENTE) {
                // checkout abandonado: nunca sera' pago por este aluno
                antiga.setStatus(StatusAssinatura.EXPIRADA);
                assinaturas.save(antiga);
                continue;
            }
            if (antiga.getStatus() != StatusAssinatura.ATIVA
                    && antiga.getStatus() != StatusAssinatura.EM_ATRASO) {
                continue;
            }
            gateway.cancelarAssinatura(antiga.getGatewaySubscriptionId());
            antiga.setStatus(StatusAssinatura.CANCELADA);
            antiga.setCancelaNoFim(true);
            assinaturas.save(antiga);
            log.info("Assinatura {} substituida pela {} do usuario {}.",
                    antiga.getId(), nova.getId(), nova.getUsuarioId());
        }
    }

    /** Maior fim de periodo ainda valido entre as OUTRAS assinaturas do mesmo plano. */
    private Instant fimRestanteDoMesmoPlano(Assinatura nova) {
        Instant maior = null;
        for (Assinatura outra : assinaturas.findByUsuarioIdOrderByCriadaEmDesc(nova.getUsuarioId())) {
            if (outra == nova || (nova.getId() != null && nova.getId().equals(outra.getId()))) {
                continue;
            }
            if (!nova.getPlanoId().equals(outra.getPlanoId()) || !outra.liberaPro()
                    || outra.getPeriodoFim() == null) {
                continue;
            }
            if (maior == null || outra.getPeriodoFim().isAfter(maior)) {
                maior = outra.getPeriodoFim();
            }
        }
        return maior;
    }

    /** Publica o aviso; o e-mail sai depois do commit (falha de SMTP nao desfaz o pagamento). */
    private void avisar(Assinatura assinatura, AvisoCobranca.Tipo tipo) {
        String plano = planos.findById(assinatura.getPlanoId()).map(Plano::getNome).orElse("seu plano");
        eventosApp.publishEvent(new AvisoCobranca(assinatura.getUsuarioId(), tipo, plano,
                assinatura.getPeriodoFim()));
    }

    /** Fim do periodo pago: um mes ou um ano de calendario (Instant nao suporta meses). */
    private Instant fimDoPeriodo(Instant inicio, Long planoId) {
        boolean anual = planos.findById(planoId)
                .map(p -> "ANUAL".equalsIgnoreCase(p.getCiclo()))
                .orElse(false);
        java.time.ZonedDateTime data = inicio.atZone(java.time.ZoneId.of("America/Sao_Paulo"));
        return (anual ? data.plusYears(1) : data.plusMonths(1)).toInstant();
    }

    private void registrarEvento(PaymentGateway.EventoWebhook evento, String corpo, Long usuarioId) {
        EventoPagamento registro = new EventoPagamento();
        registro.setGateway(gateway.id());
        registro.setGatewayEventId(evento.id());
        registro.setTipo(evento.tipo());
        registro.setPayload(corpo != null && corpo.length() > 20000 ? corpo.substring(0, 20000) : corpo);
        registro.setUsuarioId(usuarioId);
        try {
            eventos.save(registro);
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            // corrida: outra requisicao gravou o mesmo evento primeiro
            log.info("Evento {} gravado em paralelo; ignorando duplicata.", evento.id());
        }
    }

    private record Referencia(Long usuarioId, String planoCodigo) {
    }

    /** Formato combinado com o checkout: {@code usuario:<id>:plano:<codigo>}. */
    private static Referencia referencia(String valor) {
        if (valor == null || !valor.startsWith("usuario:")) {
            return null;
        }
        String[] partes = valor.split(":");
        if (partes.length < 4 || !"plano".equals(partes[2])) {
            return null;
        }
        try {
            return new Referencia(Long.parseLong(partes[1]), partes[3]);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Cancela a renovação; o acesso continua até o fim do período já pago. */
    @Transactional
    public void cancelar(Long usuarioId) {
        Assinatura assinatura = vigente(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException("Nao existe assinatura para cancelar."));
        if (assinatura.getStatus() != StatusAssinatura.ATIVA
                && assinatura.getStatus() != StatusAssinatura.EM_ATRASO) {
            throw new IllegalArgumentException("A assinatura nao esta ativa.");
        }
        gateway.cancelarAssinatura(assinatura.getGatewaySubscriptionId());
        assinatura.setStatus(StatusAssinatura.CANCELADA);
        assinatura.setCancelaNoFim(true);
        assinaturas.save(assinatura);
    }
}
