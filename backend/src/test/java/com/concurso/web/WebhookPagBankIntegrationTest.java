package com.concurso.web;

import com.concurso.domain.Assinatura;
import com.concurso.domain.Plano;
import com.concurso.domain.StatusAssinatura;
import com.concurso.repo.AssinaturaRepository;
import com.concurso.repo.PlanoRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.annotation.DirtiesContext;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.OffsetDateTime;
import java.util.HexFormat;

import static org.assertj.core.api.Assertions.assertThat;

/** Webhook de ponta a ponta: rota pública, assinatura do corpo, ativação e repetição. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"concurso.pagbank.token=tok-teste", "spring.datasource.url=jdbc:h2:mem:webhookpagbank"})
@DirtiesContext
class WebhookPagBankIntegrationTest {

    @LocalServerPort private int porta;
    @Autowired private AssinaturaRepository assinaturas;
    @Autowired private PlanoRepository planos;

    private final HttpClient http = HttpClient.newHttpClient();

    private HttpResponse<String> enviar(String corpo, String token) throws Exception {
        String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest((token + "-" + corpo).getBytes(StandardCharsets.UTF_8)));
        return http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + porta + "/api/webhooks/pagbank"))
                .header("Content-Type", "application/json").header("x-authenticity-token", hash)
                .POST(HttpRequest.BodyPublishers.ofString(corpo)).build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void pagamentoAssinadoLiberaERepetidoNaoMudaNada() throws Exception {
        Plano plano = planos.findByCodigo(Plano.BASICO).orElseThrow();
        Assinatura a = new Assinatura();
        a.setUsuarioId(7L);
        a.setPlanoId(plano.getId());
        a.setGateway("pagbank");
        a.setGatewayCheckoutId("CHEC_1");
        a.setGatewayPlanoId("PLAN_1");
        a = assinaturas.save(a);
        String corpo = "{\"id\":\"ORDE_1\",\"reference_id\":\"usuario:7:plano:BASICO:assinatura:" + a.getId()
                + "\",\"customer\":{\"name\":\"João\"},\"charges\":[{\"id\":\"CHAR_1\",\"status\":\"PAID\",\"paid_at\":\""
                + OffsetDateTime.now() + "\",\"amount\":{\"value\":" + plano.getValorCentavos()
                + ",\"currency\":\"BRL\",\"summary\":{\"paid\":" + plano.getValorCentavos() + ",\"refunded\":0}}}]}";

        assertThat(enviar(corpo, "outro-token").statusCode()).isEqualTo(401);
        assertThat(assinaturas.findById(a.getId()).orElseThrow().getStatus()).isEqualTo(StatusAssinatura.PENDENTE);

        assertThat(enviar(corpo, "tok-teste").body()).contains("PROCESSADO");
        Assinatura paga = assinaturas.findById(a.getId()).orElseThrow();
        assertThat(paga.liberaPro()).isTrue();

        assertThat(enviar(corpo, "tok-teste").body()).contains("DUPLICADO");
        assertThat(assinaturas.findById(a.getId()).orElseThrow().getPeriodoFim()).isEqualTo(paga.getPeriodoFim());

        String cancelou = "{\"event\":\"subscription.canceled\",\"resource\":{\"id\":\"SUBS_1\",\"status\":\"CANCELED\","
                + "\"plan\":{\"id\":\"PLAN_1\"},\"updated_at\":\"" + OffsetDateTime.now() + "\"}}";
        assertThat(enviar(cancelou, "tok-teste").body()).contains("PROCESSADO");
        Assinatura cancelada = assinaturas.findById(a.getId()).orElseThrow();
        assertThat(cancelada.getStatus()).isEqualTo(StatusAssinatura.CANCELADA);
        assertThat(cancelada.getGatewaySubscriptionId()).isEqualTo("SUBS_1");
        assertThat(cancelada.liberaPro()).isTrue();
    }
}
