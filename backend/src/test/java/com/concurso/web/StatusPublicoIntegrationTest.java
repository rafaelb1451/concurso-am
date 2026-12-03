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
    void resumoTrazNumerosReaisComAsProvasOficiais() throws Exception {
        HttpResponse<String> resposta = get("/api/publico/resumo");

        assertEquals(200, resposta.statusCode());
        java.util.Map<String, Long> n = new java.util.HashMap<>();
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"(\\w+)\":(\\d+)").matcher(resposta.body());
        while (m.find()) {
            n.put(m.group(1), Long.parseLong(m.group(2)));
        }
        // as provas oficiais do seed-extra precisam chegar ao banco (antes ficavam de fora por falta de assunto)
        assertTrue(n.getOrDefault("provasOficiais", 0L) > 1500, "provas oficiais no banco: " + n);
        assertTrue(n.get("questoes") >= n.get("provasOficiais"));
        assertTrue(n.get("comentadas") <= n.get("questoes"));
        assertTrue(n.getOrDefault("certames", 0L) > 3, "certames com questão ativa: " + n);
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

    @Test
    void suporteSemSmtpOfereceSoOMailtoERecusaOEnvio() throws Exception {
        HttpResponse<String> info = get("/api/publico/suporte");
        assertEquals(200, info.statusCode());
        assertTrue(info.body().contains("\"envioDisponivel\":false"), info.body());

        HttpRequest post = HttpRequest.newBuilder(URI.create("http://localhost:" + porta + "/api/publico/suporte/contato"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(
                        "{\"email\":\"a@b.com\",\"assunto\":\"Teste\",\"mensagem\":\"Mensagem longa o bastante\"}",
                        StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> r = http.send(post, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(503, r.statusCode(), r.body());
    }
}
