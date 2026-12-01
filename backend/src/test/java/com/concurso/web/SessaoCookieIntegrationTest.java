package com.concurso.web;

import com.concurso.domain.Usuario;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Sessão em cookie HttpOnly, com proteção de CSRF pelo cabeçalho X-QB. */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:sessao-cookie;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
                "spring.jpa.hibernate.ddl-auto=create-drop",
                "concurso.seed.arquivo=questoes.json",
                "concurso.seed.extra-arquivo=",
                "concurso.seed.certames-arquivo=",
                "concurso.materiais.arquivo="
        })
class SessaoCookieIntegrationTest {

    @LocalServerPort
    private int porta;

    @Autowired
    private UsuarioRepository usuarios;

    private final HttpClient http = HttpClient.newHttpClient();

    private HttpResponse<String> chamar(String metodo, String caminho, String corpo, String... cabecalhos)
            throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + porta + caminho))
                .header("Content-Type", "application/json")
                .method(metodo, corpo == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(corpo, StandardCharsets.UTF_8));
        for (int i = 0; i < cabecalhos.length; i += 2) {
            b.header(cabecalhos[i], cabecalhos[i + 1]);
        }
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    @Test
    void loginGravaCookieHttpOnlyEMutacaoExigeCabecalhoDoApp() throws Exception {
        String email = "cookie-" + System.nanoTime() + "@qb.test";
        Usuario u = new Usuario();
        u.setNome("Aluno Cookie");
        u.setEmail(email);
        u.setSenhaHash(SenhaHash.gerar("Test123456"));
        u.setEmailVerificado(true);
        usuarios.save(u);

        HttpResponse<String> login = chamar("POST", "/api/login",
                "{\"email\":\"" + email + "\",\"senha\":\"Test123456\"}");
        assertEquals(200, login.statusCode());
        String setCookie = login.headers().firstValue("Set-Cookie").orElse("");
        assertTrue(setCookie.startsWith("qb_sessao="), setCookie);
        assertTrue(setCookie.contains("HttpOnly"), setCookie);
        assertTrue(setCookie.contains("SameSite=Lax"), setCookie);
        String cookie = setCookie.substring(0, setCookie.indexOf(';'));

        assertEquals(200, chamar("GET", "/api/usuario", null, "Cookie", cookie).statusCode());
        assertEquals(403, chamar("POST", "/api/logout", "{}", "Cookie", cookie).statusCode(),
                "mutação só com o cookie (sem X-QB) é recusada: CSRF");

        HttpResponse<String> sair = chamar("POST", "/api/logout", "{}", "Cookie", cookie, "X-QB", "1");
        assertEquals(200, sair.statusCode());
        assertTrue(sair.headers().firstValue("Set-Cookie").orElse("").contains("Max-Age=0"));
        assertEquals(401, chamar("GET", "/api/usuario", null, "Cookie", cookie).statusCode(),
                "logout invalida a sessão no servidor");
    }
}
