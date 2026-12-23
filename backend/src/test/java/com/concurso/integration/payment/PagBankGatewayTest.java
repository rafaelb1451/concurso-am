package com.concurso.integration.payment;

import com.concurso.integration.payment.PaymentGateway.EventoWebhook;
import com.concurso.integration.payment.PaymentGateway.RecorrenciaGateway;
import com.concurso.integration.payment.PaymentGateway.WebhookRequest;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Contrato com o PagBank contra um servidor HTTP local; os corpos seguem os exemplos da documentação. */
class PagBankGatewayTest {

    private final ObjectMapper mapper = new ObjectMapper();
    private final Map<String, String> respostas = new ConcurrentHashMap<>();
    private final Map<String, Integer> codigos = new ConcurrentHashMap<>();
    private final List<String> chamadas = new CopyOnWriteArrayList<>();
    private volatile String ultimoCorpo = "";
    private HttpServer servidor;
    private PagBankGateway gateway;

    @BeforeEach
    void subir() throws Exception {
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/", troca -> {
            String rota = troca.getRequestMethod() + " " + troca.getRequestURI().getPath();
            chamadas.add(rota);
            ultimoCorpo = new String(troca.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            byte[] corpo = respostas.getOrDefault(rota, "{}").getBytes(StandardCharsets.UTF_8);
            troca.sendResponseHeaders(codigos.getOrDefault(rota, 200), corpo.length);
            troca.getResponseBody().write(corpo);
            troca.close();
        });
        servidor.start();
        gateway = novo("tok");
    }

    private PagBankGateway novo(String token) {
        String url = "http://127.0.0.1:" + servidor.getAddress().getPort();
        return new PagBankGateway(token, "", url, url, "https://qb.test", mapper);
    }

    @AfterEach
    void descer() {
        servidor.stop(0);
    }

    private static PaymentGateway.DadosCheckout dados(String metodo) {
        return new PaymentGateway.DadosCheckout(
                new PaymentGateway.DadosCliente("Maria Souza", "maria@teste.com", "24971563792", "92987654321"),
                "BASICO", "Básico", 2990, "MENSAL", "usuario:7:plano:BASICO:assinatura:55",
                "https://qb.test/?assinatura=sucesso", "https://qb.test/?assinatura=cancelado", metodo);
    }

    // ------------------------------------------------------------ checkout

    @Test
    void cartaoCriaRecorrenciaSemParcelarEDevolvePlano() {
        respostas.put("POST /checkouts", """
                {"id":"CHEC_1","recurrence_plan":{"id":"PLAN_1"},"links":[
                 {"rel":"SELF","href":"https://api/x"},{"rel":"PAY","href":"https://pagamento.pagbank.com.br/p?code=1"}]}""");

        assertThat(gateway.criarCheckout(dados("CARTAO"))).isEqualTo(new PaymentGateway.CheckoutCriado(
                "CHEC_1", "https://pagamento.pagbank.com.br/p?code=1", "PLAN_1"));

        JsonNode corpo = mapper.readTree(ultimoCorpo);
        assertThat(corpo.path("items").get(0).path("unit_amount").asInt()).isEqualTo(2990);
        assertThat(corpo.path("payment_methods").toString()).isEqualTo("[{\"type\":\"CREDIT_CARD\"}]");
        assertThat(corpo.path("recurrence_plan").path("interval").path("unit").asText()).isEqualTo("MONTH");
        assertThat(corpo.path("customer").path("phone").path("number").asText()).isEqualTo("987654321");
        assertThat(corpo.path("payment_notification_urls").get(0).asText())
                .isEqualTo("https://qb.test/api/webhooks/pagbank");
        assertThat(corpo.path("reference_id").asText().length()).isLessThanOrEqualTo(64);
    }

    @Test
    void pixNaoCriaRecorrencia() {
        assertThat(gateway.montarCheckout(dados("PIX")))
                .doesNotContainKeys("recurrence_plan", "payment_methods_configs");
    }

    @Test
    void cartaoSemPlanoNaRespostaFalha() {
        respostas.put("POST /checkouts", "{\"id\":\"CHEC_1\",\"links\":[{\"rel\":\"PAY\",\"href\":\"https://x\"}]}");
        assertThatThrownBy(() -> gateway.criarCheckout(dados("CARTAO"))).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void recusaDizQualCampoCorrigirSemVazarOTextoDoPagBank() {
        codigos.put("POST /checkouts", 400);
        respostas.put("POST /checkouts", "{\"error_messages\":[{\"error\":\"invalid_value\","
                + "\"description\":\"Field has an invalid value\",\"parameter_name\":\"customer.tax_id\"}]}");
        assertThatThrownBy(() -> gateway.criarCheckout(dados("PIX")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("O PagBank recusou o CPF/CNPJ. Confira os números.");
        assertThat(gateway.mensagemParaAluno("<html>")).contains("Não foi possível abrir o pagamento");
    }

    // ------------------------------------------------------------ autenticidade

    @Test
    void aceitaHashDoTokenERecusaCorpoAlterado() {
        String corpo = "{\"id\":\"ORDE_1\",\"nome\":\"João\"}";
        String hash = PagBankGateway.sha256("tok-" + corpo);
        assertThat(gateway.webhookValido(new WebhookRequest(hash, "", null, corpo))).isTrue();
        assertThat(gateway.webhookValido(new WebhookRequest(hash, "", null, corpo + " "))).isFalse();
        assertThat(gateway.webhookValido(new WebhookRequest(null, null, null, corpo))).isFalse();
        assertThat(novo("").webhookValido(new WebhookRequest(
                PagBankGateway.sha256("-" + corpo), "", null, corpo))).isFalse();
    }

    @Test
    void aceitaAssinaturaEcdsaEBuscaAChaveUmaVezSo() throws Exception {
        KeyPairGenerator gerador = KeyPairGenerator.getInstance("EC");
        gerador.initialize(256);
        KeyPair par = gerador.generateKeyPair();
        respostas.put("GET /public-keys", "{\"public_key\":\""
                + Base64.getEncoder().encodeToString(par.getPublic().getEncoded()) + "\"}");
        String corpo = "{\"event\":\"x\"}";
        Signature s = Signature.getInstance("SHA256withECDSA");
        s.initSign(par.getPrivate());
        s.update(corpo.getBytes(StandardCharsets.UTF_8));
        String assinatura = Base64.getEncoder().encodeToString(s.sign());

        assertThat(gateway.webhookValido(new WebhookRequest(null, "[lixo, " + assinatura + "]", null, corpo))).isTrue();
        for (int i = 0; i < 5; i++) {
            assertThat(gateway.webhookValido(new WebhookRequest(null, assinatura, null, corpo + i))).isFalse();
        }
        assertThat(chamadas).containsExactly("GET /public-keys");
    }

    // ------------------------------------------------------------ traducao

    private static String pedido(String cobrancas) {
        return "{\"id\":\"ORDE_1\",\"reference_id\":\"usuario:7:plano:BASICO:assinatura:55\",\"charges\":["
                + cobrancas + "]}";
    }

    private static String cobranca(String id, String status, int pago, int estornado) {
        return "{\"id\":\"" + id + "\",\"status\":\"" + status + "\",\"paid_at\":\"2026-12-21T23:30:24.352-03:00\","
                + "\"amount\":{\"value\":2990,\"currency\":\"BRL\",\"summary\":{\"total\":2990,\"paid\":" + pago
                + ",\"refunded\":" + estornado + "}}}";
    }

    @Test
    void pagamentoAprovadoDepoisDeUmaRecusa() {
        EventoWebhook e = gateway.traduzir(pedido(cobranca("CHAR_1", "DECLINED", 0, 0) + ","
                + cobranca("CHAR_2", "PAID", 2990, 0)));
        assertThat(e.pago()).isTrue();
        assertThat(e.id()).startsWith("CHAR_2:PAID");
        assertThat(e.valorCentavos()).isEqualTo(2990);
        assertThat(e.referenciaExterna()).endsWith("assinatura:55");
        // conta do fim do dia em Brasilia
        assertThat(e.vencimento()).isEqualTo(Instant.parse("2026-12-22T02:59:59Z"));
    }

    @Test
    void estornoTotalParcialERecusa() {
        assertThat(gateway.traduzir(pedido(cobranca("CHAR_1", "CANCELED", 2990, 2990))).tipo())
                .isEqualTo("PAYMENT_REFUNDED");
        assertThat(gateway.traduzir(pedido(cobranca("CHAR_1", "PAID", 2990, 500))).tipo())
                .isEqualTo("PAYMENT_PARTIALLY_REFUNDED");
        EventoWebhook recusa = gateway.traduzir(pedido(cobranca("CHAR_1", "DECLINED", 0, 0)));
        assertThat(recusa.tipo()).isEqualTo("PAYMENT_DECLINED");
        assertThat(recusa.pago()).isFalse();
    }

    @Test
    void checkoutExpiradoNaoTemEfeito() {
        EventoWebhook e = gateway.traduzir("{\"id\":\"CHEC_1\",\"status\":\"EXPIRED\"}");
        assertThat(e.tipo()).isEqualTo("CHECKOUT_EXPIRED");
        assertThat(e.pago()).isFalse();
    }

    private EventoWebhook assinatura(String evento, String status) {
        return gateway.traduzir("{\"event\":\"" + evento + "\",\"resource\":{\"id\":\"SUBS_1\",\"status\":\"" + status
                + "\",\"plan\":{\"id\":\"PLAN_1\"},\"updated_at\":\"2027-01-21T04:06:44.809-03:00\"}}");
    }

    @Test
    void eventosDeRecorrencia() {
        EventoWebhook renovou = assinatura("subscription.recurrence", "ACTIVE");
        assertThat(renovou.pago()).isTrue();
        assertThat(renovou.assinaturaId()).isEqualTo("SUBS_1");
        assertThat(renovou.planoId()).isEqualTo("PLAN_1");
        assertThat(renovou.id().length()).isLessThanOrEqualTo(120);

        assertThat(assinatura("subscription.recurrence", "OVERDUE").tipo()).isEqualTo("PAYMENT_OVERDUE");
        assertThat(assinatura("subscription.canceled", "CANCELED").tipo()).isEqualTo("SUBSCRIPTION_DELETED");
        assertThat(assinatura("subscription.suspended", "SUSPENDED").tipo()).isEqualTo("SUBSCRIPTION_INACTIVATED");
        assertThat(assinatura("subscription.initial", "ACTIVE").pago()).isFalse();
        assertThat(assinatura("subscription.activated", "ACTIVE").pago()).isFalse();
    }

    @Test
    void corpoDesconhecidoEhRecusado() {
        assertThatThrownBy(() -> gateway.traduzir("{}")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> gateway.traduzir("nada")).isInstanceOf(IllegalArgumentException.class);
    }

    // ------------------------------------------------------------ cancelamento

    @Test
    void cancelaPeloIdOuProcuraPeloPlano() {
        gateway.cancelarAssinatura(new RecorrenciaGateway("SUBS_9", "PLAN_9", Instant.now()));
        assertThat(chamadas).containsExactly("PUT /subscriptions/SUBS_9/cancel");

        chamadas.clear();
        respostas.put("GET /subscriptions", """
                {"subscriptions":[{"id":"SUBS_1","plan":{"id":"PLAN_1"}},{"id":"SUBS_2","plan":{"id":"PLAN_2"}}]}""");
        gateway.cancelarAssinatura(new RecorrenciaGateway(null, "PLAN_2", Instant.now()));
        assertThat(chamadas).containsExactly("GET /subscriptions", "PUT /subscriptions/SUBS_2/cancel");
    }

    @Test
    void pixNaoTemOQueCancelar() {
        gateway.cancelarAssinatura(new RecorrenciaGateway(null, "", Instant.now()));
        assertThat(chamadas).isEmpty();
    }

    @Test
    void cancelamentoRecusadoSoPassaSeJaEstavaEncerrada() {
        codigos.put("PUT /subscriptions/SUBS_1/cancel", 409);
        respostas.put("GET /subscriptions/SUBS_1", "{\"status\":\"CANCELED\"}");
        RecorrenciaGateway r = new RecorrenciaGateway("SUBS_1", "PLAN_1", Instant.now());
        gateway.cancelarAssinatura(r);

        respostas.put("GET /subscriptions/SUBS_1", "{\"status\":\"ACTIVE\"}");
        assertThatThrownBy(() -> gateway.cancelarAssinatura(r)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> gateway.cancelarAssinatura(new RecorrenciaGateway("", "PLAN_X", Instant.now())))
                .isInstanceOf(IllegalStateException.class);
    }
}
