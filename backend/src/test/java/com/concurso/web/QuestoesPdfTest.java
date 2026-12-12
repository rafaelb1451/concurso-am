package com.concurso.web;

import com.concurso.domain.Assinatura;
import com.concurso.domain.Plano;
import com.concurso.domain.StatusAssinatura;
import com.concurso.domain.Usuario;
import com.concurso.repo.AssinaturaRepository;
import com.concurso.repo.PlanoRepository;
import com.concurso.repo.UsuarioRepository;
import com.concurso.service.SenhaHash;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Caderno de questões em PDF: livre para todos sem gabarito; gabarito só em plano pago. */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:questoes-pdf;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
                "spring.jpa.hibernate.ddl-auto=create-drop",
                "concurso.seed.arquivo=questoes.json",
                "concurso.seed.extra-arquivo=",
                "concurso.seed.certames-arquivo="
        })
class QuestoesPdfTest {

    @LocalServerPort
    private int porta;
    @Autowired
    private UsuarioRepository usuarios;
    @Autowired
    private PlanoRepository planos;
    @Autowired
    private AssinaturaRepository assinaturas;

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void freeBaixaCadernoSemGabaritoEPagoComGabarito() throws Exception {
        String free = entrar(false);
        HttpResponse<byte[]> r = pdf("/api/questoes/pdf?quantidade=5", free);
        assertEquals(200, r.statusCode());
        assertEquals("application/pdf", r.headers().firstValue("Content-Type").orElse(""));
        assertEquals("%PDF", new String(r.body(), 0, 4, StandardCharsets.ISO_8859_1));
        assertTrue(r.body().length > 1024);

        assertEquals(403, pdf("/api/questoes/pdf?quantidade=5&gabarito=true", free).statusCode());

        String pago = entrar(true);
        HttpResponse<byte[]> g = pdf("/api/questoes/pdf?quantidade=5&gabarito=true", pago);
        assertEquals(200, g.statusCode());
        assertTrue(g.body().length > 1024);
    }

    @Test
    void exigeAutenticacao() throws Exception {
        assertEquals(401, pdf("/api/questoes/pdf", null).statusCode());
    }

    private String entrar(boolean pago) throws Exception {
        String email = "qpdf-" + System.nanoTime() + "@qb.test";
        Usuario u = new Usuario();
        u.setNome("Aluno PDF");
        u.setEmail(email);
        u.setSenhaHash(SenhaHash.gerar("Test123456"));
        u.setEmailVerificado(true);
        usuarios.save(u);
        if (pago) {
            Plano basico = planos.findByCodigo(Plano.BASICO).orElseThrow();
            Assinatura a = new Assinatura();
            a.setUsuarioId(u.getId());
            a.setPlanoId(basico.getId());
            a.setGateway("manual");
            a.setStatus(StatusAssinatura.ATIVA);
            a.setPeriodoInicio(Instant.now());
            a.setPeriodoFim(Instant.now().plusSeconds(3600));
            assinaturas.save(a);
        }
        HttpRequest login = HttpRequest.newBuilder(URI.create("http://localhost:" + porta + "/api/login"))
                .header("Content-Type", "application/json").header("X-QB", "1")
                .POST(HttpRequest.BodyPublishers.ofString(
                        "{\"email\":\"" + email + "\",\"senha\":\"Test123456\"}", StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> resposta = http.send(login, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, resposta.statusCode());
        return resposta.headers().allValues("Set-Cookie").stream()
                .filter(c -> c.startsWith("qb_sessao=")).findFirst().orElseThrow().split(";")[0];
    }

    private HttpResponse<byte[]> pdf(String caminho, String cookie) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + porta + caminho))
                .header("X-QB", "1");
        if (cookie != null) b.header("Cookie", cookie);
        return http.send(b.GET().build(), HttpResponse.BodyHandlers.ofByteArray());
    }
}
