package com.concurso.web;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** AdSense ligado (IDs ficticios): onde o anuncio pode e onde nao pode aparecer. */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:anuncios;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
                "spring.jpa.hibernate.ddl-auto=create-drop",
                "concurso.seed.arquivo=questoes.json",
                "concurso.seed.extra-arquivo=",
                "concurso.seed.certames-arquivo=",
                "concurso.materiais.arquivo=classpath:materiais-anuncios-teste.json",
                "concurso.adsense.habilitado=true",
                "concurso.adsense.publisher-id=ca-pub-0000000000000000",
                "concurso.adsense.slot-artigo=1111111111",
                "concurso.adsense.slot-lista=2222222222",
                "concurso.adsense.slot-lateral=3333333333",
                "concurso.seo.url=https://qbconcurso.com.br"
        })
class AnunciosIntegrationTest {

    @LocalServerPort
    private int porta;

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void paginaDeConteudoLevaBlocosAvisoECspComNonce() throws Exception {
        HttpResponse<String> r = get("/materiais/texto-longo", null);
        String html = r.body();
        assertTrue(html.contains("data-ad-slot=\"1111111111\""), "bloco no fim do texto");
        assertTrue(html.contains("data-ad-slot=\"3333333333\""), "bloco lateral");
        assertTrue(html.contains("id=\"consentimento\""));
        assertTrue(html.contains("Preferências de cookies"));
        assertFalse(html.contains("<script async"), "o script do Google nao vem no HTML: depende do aceite");

        String csp = r.headers().firstValue("content-security-policy").orElse("");
        String nonce = html.replaceAll("(?s).*<script nonce=\"([^\"]+)\".*", "$1");
        assertTrue(csp.contains("'nonce-" + nonce + "'") && csp.contains("'strict-dynamic'"), csp);
        assertNotEquals(csp, get("/materiais/texto-longo", null).headers().firstValue("content-security-policy").orElse(""),
                "nonce novo a cada resposta");
        assertEquals("private, no-cache", r.headers().firstValue("cache-control").orElse(""));
    }

    @Test
    void semAnuncioParaQuemEstaLogadoNemEmPaginaCurtaOuInstitucional() throws Exception {
        assertSemAnuncio(get("/materiais/texto-longo", "qb_sessao=qualquer"));
        assertSemAnuncio(get("/materiais/texto-curto", null));
        for (String caminho : new String[]{"/sobre", "/contato", "/planos", "/faq", "/editais"}) {
            assertSemAnuncio(get(caminho, null));
        }
    }

    @Test
    void publisherVaiParaAdsTxtEMetaTag() throws Exception {
        assertEquals("google.com, pub-0000000000000000, DIRECT, f08c47fec0942fa0", get("/ads.txt", null).body().strip());
        assertTrue(get("/sobre", null).body()
                .contains("<meta name=\"google-adsense-account\" content=\"ca-pub-0000000000000000\">"));
    }

    private static void assertSemAnuncio(HttpResponse<String> r) {
        assertEquals(200, r.statusCode());
        assertFalse(r.body().contains("adsbygoogle"), r.uri().toString());
        assertFalse(r.body().contains("<!--anuncio"), r.uri().toString());
        assertTrue(r.headers().firstValue("content-security-policy").isEmpty(), r.uri().toString());
    }

    private HttpResponse<String> get(String caminho, String cookie) throws Exception {
        HttpRequest.Builder req = HttpRequest.newBuilder(URI.create("http://localhost:" + porta + caminho))
                .header("Accept", "text/html");
        if (cookie != null) {
            req.header("Cookie", cookie);
        }
        return http.send(req.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }
}
