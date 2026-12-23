package com.concurso.service;

import com.concurso.domain.Assinatura;
import com.concurso.domain.EventoPagamento;
import com.concurso.domain.Plano;
import com.concurso.domain.StatusAssinatura;
import com.concurso.integration.payment.PaymentGateway;
import com.concurso.repo.AssinaturaCertameRepository;
import com.concurso.repo.AssinaturaRepository;
import com.concurso.repo.EventoPagamentoRepository;
import com.concurso.repo.PlanoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Regras do webhook de pagamento: token obrigatório, idempotência e transições de estado.
 *
 * <p>O gateway é substituído por um dublê: o que está sob teste é a decisão de negócio, não a
 * chamada HTTP.</p>
 */
@ExtendWith(MockitoExtension.class)
class AssinaturaServiceTest {

    @Mock private PlanoRepository planos;
    @Mock private AssinaturaRepository assinaturas;
    @Mock private EventoPagamentoRepository eventos;
    @Mock private AssinaturaCertameRepository certames;

    private GatewayFake gateway;
    private AssinaturaService service;

    @BeforeEach
    void setUp() {
        gateway = new GatewayFake();
        service = new AssinaturaService(gateway, planos, assinaturas, eventos, certames, "https://qb.test");
        Plano mensal = new Plano();
        mensal.setCodigo(Plano.BASICO);
        mensal.setNome("Básico");
        mensal.setCiclo("MENSAL");
        mensal.setLimiteDiarioQuestoes(-1);
        mensal.setValorCentavos(2990);
        mensal.setCertamesMaximos(1);
        lenient().when(planos.findById(1L)).thenReturn(Optional.of(mensal));
    }

    private Assinatura assinaturaAtiva() {
        Assinatura a = new Assinatura();
        a.setUsuarioId(7L);
        a.setPlanoId(1L);
        a.setGateway("fake");
        a.setGatewaySubscriptionId("sub_1");
        a.setStatus(StatusAssinatura.ATIVA);
        a.setPeriodoFim(Instant.now().plusSeconds(3600));
        return a;
    }

    @Test
    @DisplayName("webhook com token invalido e' rejeitado com 401")
    void rejeitaTokenInvalido() {
        gateway.tokenValido = false;

        assertThatThrownBy(() -> service.processarWebhook("token-errado", "{}"))
                .isInstanceOf(AuthException.class)
                .extracting(e -> ((AuthException) e).getStatus())
                .isEqualTo(HttpStatus.UNAUTHORIZED);

        verify(eventos, never()).save(any());
    }

    @Test
    @DisplayName("pagamento com valor diferente do plano e' ignorado")
    void valorDivergenteEhIgnorado() {
        Assinatura assinatura = assinaturaAtiva();
        assinatura.setStatus(StatusAssinatura.PENDENTE);
        gateway.eventId = "evt-valor";
        gateway.valorCentavos = 100L; // R$ 1,00 num plano de R$ 29,90
        when(eventos.findByGatewayAndGatewayEventId("fake", "evt-valor")).thenReturn(Optional.empty());
        when(assinaturas.findByGatewayAndGatewaySubscriptionId("fake", "sub_1"))
                .thenReturn(Optional.of(assinatura));

        AssinaturaService.ResultadoWebhook resultado = service.processarWebhook("ok", "{}");

        assertThat(resultado).isEqualTo(AssinaturaService.ResultadoWebhook.IGNORADO);
        assertThat(assinatura.getStatus()).isEqualTo(StatusAssinatura.PENDENTE);
        verify(assinaturas, never()).save(any());
    }

    @Test
    @DisplayName("evento duplicado nao aplica efeito de novo")
    void eventoDuplicadoNaoReprocessa() {
        when(eventos.findByGatewayAndGatewayEventId("fake", "evt-1"))
                .thenReturn(Optional.of(new EventoPagamento()));

        AssinaturaService.ResultadoWebhook resultado = service.processarWebhook("ok", "{}");

        assertThat(resultado).isEqualTo(AssinaturaService.ResultadoWebhook.DUPLICADO);
        verify(assinaturas, never()).save(any());
    }

    @Test
    @DisplayName("pagamento confirmado ativa a assinatura e libera o PRO")
    void pagamentoConfirmadoAtiva() {
        Assinatura assinatura = assinaturaAtiva();
        assinatura.setStatus(StatusAssinatura.PENDENTE);
        when(eventos.findByGatewayAndGatewayEventId("fake", "evt-1")).thenReturn(Optional.empty());
        when(assinaturas.findByGatewayAndGatewaySubscriptionId("fake", "sub_1"))
                .thenReturn(Optional.of(assinatura));
        gateway.tipo = "PAYMENT_CONFIRMED";
        gateway.pago = true;

        AssinaturaService.ResultadoWebhook resultado = service.processarWebhook("ok", "{}");

        assertThat(resultado).isEqualTo(AssinaturaService.ResultadoWebhook.PROCESSADO);
        assertThat(assinatura.getStatus()).isEqualTo(StatusAssinatura.ATIVA);
        assertThat(assinatura.getPeriodoFim()).isAfter(Instant.now());
        assertThat(assinatura.liberaPro()).isTrue();
        verify(assinaturas).save(assinatura);
        verify(eventos).save(any());
    }

    @Test
    @DisplayName("falha de pagamento entra em EM_ATRASO com carencia")
    void falhaDePagamentoDaCarencia() {
        Assinatura assinatura = assinaturaAtiva();
        gateway.eventId = "evt-2";
        when(eventos.findByGatewayAndGatewayEventId("fake", "evt-2")).thenReturn(Optional.empty());
        when(assinaturas.findByGatewayAndGatewaySubscriptionId("fake", "sub_1"))
                .thenReturn(Optional.of(assinatura));
        gateway.tipo = "PAYMENT_OVERDUE";
        gateway.pago = false;

        service.processarWebhook("ok", "{}");

        assertThat(assinatura.getStatus()).isEqualTo(StatusAssinatura.EM_ATRASO);
        assertThat(assinatura.getCarenciaFim()).isNotNull();
        // durante a carencia o acesso continua
        assertThat(assinatura.liberaPro()).isTrue();
    }

    @Test
    @DisplayName("evento de assinatura inexistente e' ignorado, mas fica registrado")
    void eventoDesconhecidoEhIgnorado() {
        gateway.eventId = "evt-3";
        when(eventos.findByGatewayAndGatewayEventId("fake", "evt-3")).thenReturn(Optional.empty());
        gateway.assinaturaId = "sub-desconhecida";
        gateway.referencia = "";
        gateway.tipo = "PAYMENT_CONFIRMED";
        gateway.pago = true;

        AssinaturaService.ResultadoWebhook resultado = service.processarWebhook("ok", "{}");

        assertThat(resultado).isEqualTo(AssinaturaService.ResultadoWebhook.IGNORADO);
        verify(assinaturas, never()).save(any());
        verify(eventos).save(any());
    }

    @Test
    @DisplayName("cancelamento mantem o acesso ate o fim do periodo pago")
    void cancelamentoRespeitaPeriodoPago() {
        Assinatura assinatura = assinaturaAtiva();
        when(assinaturas.findByUsuarioIdOrderByCriadaEmDesc(7L))
                .thenReturn(java.util.List.of(assinatura));

        service.cancelar(7L);

        assertThat(assinatura.getStatus()).isEqualTo(StatusAssinatura.CANCELADA);
        assertThat(assinatura.isCancelaNoFim()).isTrue();
        // o periodo pago ainda nao terminou: continua valendo
        assertThat(assinatura.liberaPro()).isTrue();
        assertThat(gateway.cancelamentoPedido).isTrue();
    }


    @Test
    @DisplayName("estorno revoga o acesso na hora")
    void estornoRevogaAcesso() {
        Assinatura assinatura = assinaturaAtiva();
        gateway.eventId = "evt-ref";
        when(eventos.findByGatewayAndGatewayEventId("fake", "evt-ref")).thenReturn(Optional.empty());
        when(assinaturas.findByGatewayAndGatewaySubscriptionId("fake", "sub_1"))
                .thenReturn(Optional.of(assinatura));
        gateway.tipo = "PAYMENT_REFUNDED";
        gateway.pago = false;

        service.processarWebhook("ok", "{}");

        assertThat(assinatura.getStatus()).isEqualTo(StatusAssinatura.EXPIRADA);
        assertThat(assinatura.liberaPro()).isFalse();
    }
    @Test
    @DisplayName("assinatura pendente nao libera PRO")
    void pendenteNaoLibera() {
        Assinatura assinatura = assinaturaAtiva();
        assinatura.setStatus(StatusAssinatura.PENDENTE);
        assertThat(assinatura.liberaPro()).isFalse();
    }

    @Test
    @DisplayName("assinatura expirada nao libera PRO")
    void expiradaNaoLibera() {
        Assinatura assinatura = assinaturaAtiva();
        assinatura.setPeriodoFim(Instant.now().minusSeconds(60));
        assertThat(assinatura.liberaPro()).isFalse();
    }

    @Test
    @DisplayName("iniciar checkout devolve a url hospedada do gateway")
    void checkoutDevolveUrl() {
        gateway.url = "https://pagamento.test/checkout/abc";

        when(assinaturas.save(any(Assinatura.class))).thenAnswer(inv -> inv.getArgument(0));
        when(certames.save(any())).thenAnswer(inv -> inv.getArgument(0));

        String url = service.iniciarCheckout(7L, 1L, java.util.List.of("PM-AM"),
                new PaymentGateway.DadosCliente(
                "Aluno", "aluno@teste.com", "24971563792", "11987654321"),
                "CARTAO");

        assertThat(url).isEqualTo("https://pagamento.test/checkout/abc");
        verify(assinaturas).save(any(Assinatura.class));
        verify(certames).save(any(com.concurso.domain.AssinaturaCertame.class));
    }


    @Test
    @DisplayName("PAYMENT_RECEIVED da mesma cobranca nao estende o periodo (cartao liquida ~30 dias depois)")
    void recebimentoDaMesmaCobrancaNaoEstende() {
        Instant vencimento = Instant.now().minus(java.time.Duration.ofDays(29));
        gateway.vencimento = vencimento;
        Assinatura assinatura = assinaturaAtiva();
        assinatura.setStatus(StatusAssinatura.PENDENTE);
        assinatura.setPeriodoFim(null);
        when(eventos.findByGatewayAndGatewayEventId(eq("fake"), anyString())).thenReturn(Optional.empty());
        when(assinaturas.findByGatewayAndGatewaySubscriptionId("fake", "sub_1"))
                .thenReturn(Optional.of(assinatura));

        gateway.eventId = "evt-confirmado";
        service.processarWebhook("ok", "{}");
        Instant fimAposConfirmacao = assinatura.getPeriodoFim();

        gateway.eventId = "evt-recebido";
        gateway.tipo = "PAYMENT_RECEIVED";
        service.processarWebhook("ok", "{}");

        assertThat(assinatura.getPeriodoFim()).isEqualTo(fimAposConfirmacao);
        // o periodo conta do vencimento: termina ~1 mes depois dele, nao de "agora"
        assertThat(fimAposConfirmacao).isBefore(Instant.now().plus(java.time.Duration.ofDays(5)));
    }

    @Test
    @DisplayName("primeira cobranca grava o id da assinatura recorrente (senao cancelar nao chega ao gateway)")
    void gravaIdDaAssinaturaDoGateway() {
        Assinatura assinatura = assinaturaAtiva();
        assinatura.setStatus(StatusAssinatura.PENDENTE);
        assinatura.setGatewaySubscriptionId(null);
        assinatura.setGatewayCheckoutId("checkout_1");
        when(eventos.findByGatewayAndGatewayEventId("fake", "evt-1")).thenReturn(Optional.empty());
        when(assinaturas.findByGatewayAndGatewaySubscriptionId("fake", "sub_1")).thenReturn(Optional.empty());
        when(assinaturas.findByGatewayAndGatewayCheckoutId("fake", "checkout_1"))
                .thenReturn(Optional.of(assinatura));

        service.processarWebhook("ok", "{}");

        assertThat(assinatura.getStatus()).isEqualTo(StatusAssinatura.ATIVA);
        assertThat(assinatura.getGatewaySubscriptionId()).isEqualTo("sub_1");
    }

    @Test
    @DisplayName("vencimento de checkout nunca pago nao da carencia gratis")
    void vencimentoDeCheckoutNaoPagoNaoLibera() {
        Assinatura assinatura = assinaturaAtiva();
        assinatura.setStatus(StatusAssinatura.PENDENTE);
        assinatura.setPeriodoFim(null);
        gateway.eventId = "evt-venc";
        gateway.tipo = "PAYMENT_OVERDUE";
        gateway.pago = false;
        when(eventos.findByGatewayAndGatewayEventId("fake", "evt-venc")).thenReturn(Optional.empty());
        when(assinaturas.findByGatewayAndGatewaySubscriptionId("fake", "sub_1"))
                .thenReturn(Optional.of(assinatura));

        service.processarWebhook("ok", "{}");

        assertThat(assinatura.getStatus()).isEqualTo(StatusAssinatura.EXPIRADA);
        assertThat(assinatura.liberaPro()).isFalse();
    }

    @Test
    @DisplayName("troca de plano cancela a renovacao da assinatura antiga e a nova passa a valer")
    void trocaDePlanoCancelaAntiga() {
        Assinatura antiga = assinaturaAtiva();
        antiga.setGatewaySubscriptionId("sub_antiga");
        antiga.setPeriodoFim(Instant.now().plus(java.time.Duration.ofDays(200)));
        Assinatura nova = assinaturaAtiva();
        nova.setStatus(StatusAssinatura.PENDENTE);
        nova.setPeriodoFim(null);
        when(eventos.findByGatewayAndGatewayEventId("fake", "evt-1")).thenReturn(Optional.empty());
        when(assinaturas.findByGatewayAndGatewaySubscriptionId("fake", "sub_1"))
                .thenReturn(Optional.of(nova));
        when(assinaturas.findByUsuarioIdOrderByCriadaEmDesc(7L))
                .thenReturn(java.util.List.of(nova, antiga));

        service.processarWebhook("ok", "{}");

        assertThat(nova.getStatus()).isEqualTo(StatusAssinatura.ATIVA);
        assertThat(antiga.getStatus()).isEqualTo(StatusAssinatura.CANCELADA);
        assertThat(gateway.canceladas).containsExactly("sub_antiga");
        assertThat(service.assinaturaAtual(7L)).contains(nova);
    }

    @Test
    @DisplayName("gateway nao confirmou o cancelamento: a assinatura continua ativa e o aluno e' avisado")
    void cancelamentoNaoConfirmadoNaoFinge() {
        Assinatura assinatura = assinaturaAtiva();
        gateway.falhaAoCancelar = true;
        when(assinaturas.findByUsuarioIdOrderByCriadaEmDesc(7L)).thenReturn(java.util.List.of(assinatura));

        assertThatThrownBy(() -> service.cancelar(7L)).isInstanceOf(AuthException.class)
                .hasMessageContaining("renovação continua ativa");

        assertThat(assinatura.getStatus()).isEqualTo(StatusAssinatura.ATIVA);
    }

    @Test
    @DisplayName("assinatura do gateway antigo cancela so' do nosso lado")
    void cancelarGatewayAntigoNaoChamaOAtual() {
        Assinatura assinatura = assinaturaAtiva();
        assinatura.setGateway("asaas");
        when(assinaturas.findByUsuarioIdOrderByCriadaEmDesc(7L)).thenReturn(java.util.List.of(assinatura));

        service.cancelar(7L);

        assertThat(assinatura.getStatus()).isEqualTo(StatusAssinatura.CANCELADA);
        assertThat(gateway.canceladas).isEmpty();
    }

    @Test
    @DisplayName("excluir a conta para a cobranca das assinaturas que renovam")
    void exclusaoEncerraRenovacao() {
        when(assinaturas.findByUsuarioIdOrderByCriadaEmDesc(7L)).thenReturn(java.util.List.of(assinaturaAtiva()));

        service.encerrarRenovacoes(7L);

        assertThat(gateway.canceladas).containsExactly("sub_1");
    }

    @Test
    @DisplayName("evento de renovacao casa pelo plano do checkout e guarda o id da assinatura")
    void casaPeloPlanoDeRecorrencia() {
        Assinatura assinatura = assinaturaAtiva();
        assinatura.setGatewaySubscriptionId(null);
        gateway.planoId = "plano_1";
        gateway.tipo = "subscription.initial";
        gateway.pago = false;
        when(eventos.findByGatewayAndGatewayEventId("fake", "evt-1")).thenReturn(Optional.empty());
        when(assinaturas.findByGatewayAndGatewaySubscriptionId("fake", "sub_1")).thenReturn(Optional.empty());
        when(assinaturas.findByGatewayAndGatewayPlanoId("fake", "plano_1")).thenReturn(Optional.of(assinatura));

        service.processarWebhook("ok", "{}");

        assertThat(assinatura.getGatewaySubscriptionId()).isEqualTo("sub_1");
        assertThat(assinatura.getStatus()).isEqualTo(StatusAssinatura.ATIVA);
    }

    @Test
    @DisplayName("assinatura nunca paga e cancelada no gateway nao libera acesso")
    void canceladaSemPagamentoNaoLibera() {
        Assinatura assinatura = assinaturaAtiva();
        assinatura.setStatus(StatusAssinatura.PENDENTE);
        assinatura.setPeriodoFim(null);
        gateway.tipo = "SUBSCRIPTION_DELETED";
        gateway.pago = false;
        when(eventos.findByGatewayAndGatewayEventId("fake", "evt-1")).thenReturn(Optional.empty());
        when(assinaturas.findByGatewayAndGatewaySubscriptionId("fake", "sub_1"))
                .thenReturn(Optional.of(assinatura));

        service.processarWebhook("ok", "{}");

        assertThat(assinatura.liberaPro()).isFalse();
    }

    @Test
    @DisplayName("referencia com assinatura de outro aluno ou gateway nao ativa nada")
    void referenciaDeOutroAlunoNaoAtiva() {
        Assinatura alheia = assinaturaAtiva();
        alheia.setUsuarioId(8L);
        gateway.assinaturaId = "";
        gateway.referencia = "usuario:7:plano:BASICO:assinatura:55";
        when(eventos.findByGatewayAndGatewayEventId("fake", "evt-1")).thenReturn(Optional.empty());
        when(assinaturas.findByGatewayAndGatewayCheckoutId("fake", "checkout_1")).thenReturn(Optional.empty());
        when(assinaturas.findById(55L)).thenReturn(Optional.of(alheia));

        assertThat(service.processarWebhook("ok", "{}")).isEqualTo(AssinaturaService.ResultadoWebhook.IGNORADO);
    }

    /** Dublê do gateway: permite forçar respostas sem rede. */
    private static final class GatewayFake implements PaymentGateway {

        boolean tokenValido = true;
        boolean cancelamentoPedido = false;
        boolean falhaAoCancelar = false;
        String planoId = "";
        String tipo = "PAYMENT_CONFIRMED";
        boolean pago = true;
        String assinaturaId = "sub_1";
        String referencia = "usuario:7:plano:PRO_MENSAL";
        String url = "https://pagamento.test/abc";
        String eventId = "evt-1";
        long valorCentavos = 2990;
        Instant vencimento = Instant.now();
        java.util.List<String> canceladas = new java.util.ArrayList<>();

        @Override
        public String id() {
            return "fake";
        }

        @Override
        public boolean configurado() {
            return true;
        }

        @Override
        public CheckoutCriado criarCheckout(DadosCheckout dados) {
            return new CheckoutCriado("checkout_1", url, "plano_1");
        }

        @Override
        public void cancelarAssinatura(RecorrenciaGateway r) {
            if (falhaAoCancelar) {
                throw new IllegalStateException("fora do ar");
            }
            cancelamentoPedido = true;
            canceladas.add(r.assinaturaId());
        }

        @Override
        public boolean webhookValido(String tokenRecebido) {
            return tokenValido;
        }

        @Override
        public EventoWebhook traduzir(String corpoBruto) {
            return new EventoWebhook(eventId, tipo, assinaturaId,
                    "checkout_1", referencia, vencimento, pago, valorCentavos, "BRL", planoId);
        }
    }
}
