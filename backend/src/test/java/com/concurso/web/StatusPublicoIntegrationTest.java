package com.concurso.web;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.annotation.DirtiesContext;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * O endpoint público de status é a primeira coisa que se olha num deploy.
 *
 * <p>Ele precisa: responder sem login (senão não serve para diagnosticar), trazer o estado de
 * banco/e-mail/pagamento e, principalmente, **não vazar segredo**.</p>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DirtiesContext
class StatusPublicoIntegrationTest {

    @LocalServerPort
    private int porta;

    private final HttpClient http = HttpClient.newHttpClient();

    private HttpResponse<String> get(String caminho) throws Exception {
        HttpRequest requisicao = HttpRequest.newBuilder(URI.create("http://localhost:" + porta + caminho))
                .GET()
                .build();
        return http.send(requisicao, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    @Test
    void statusRespondeSemLogin() throws Exception {
        HttpResponse<String> resposta = get("/api/publico/status");

        assertEquals(200, resposta.statusCode());
        String corpo = resposta.body();
        assertTrue(corpo.contains("\"ok\""), "deve informar se o banco respondeu");
        assertTrue(corpo.contains("\"questoes\""), "deve informar a quantidade de questões");
        assertTrue(corpo.contains("\"pagamentoConfigurado\""), "deve informar o estado do pagamento");
        assertTrue(corpo.contains("\"tokenWebhookPresente\""), "deve informar o token do webhook");
    }

    @Test
    void statusNaoVazaSegredo() throws Exception {
        String corpo = get("/api/publico/status").body().toLowerCase();

        assertFalse(corpo.contains("$aact_"), "nunca expor a chave do gateway");
        assertFalse(corpo.contains("password"), "nunca expor senha");
        assertFalse(corpo.contains("api-key"), "nunca expor chave de API");
        assertFalse(corpo.contains("webhook-token\""), "só o booleano, nunca o valor");
        assertFalse(corpo.contains("bearer "), "nunca expor token de sessão");
    }
}
