package com.concurso.web;

import com.concurso.domain.Usuario;
import com.concurso.repo.QuestionRepository;
import com.concurso.repo.UsuarioRepository;
import com.concurso.service.SenhaHash;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Limite diário do FREE: a resposta conta o que resta e a 21ª recebe 429 com upsell. */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:limitefree;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
                "spring.jpa.hibernate.ddl-auto=create-drop",
                "concurso.seed.arquivo=questoes.json",
                "concurso.seed.extra-arquivo=",
                "concurso.seed.certames-arquivo=",
                "concurso.materiais.arquivo="
        })
class LimiteFreeIntegrationTest {

    @LocalServerPort
    private int porta;

    @Autowired
    private ObjectMapper mapper;

    @Autowired
    private UsuarioRepository usuarios;

    @Autowired
    private QuestionRepository questoes;

    private final HttpClient http = HttpClient.newHttpClient();

    private HttpResponse<String> chamar(String metodo, String caminho, String corpo, String token) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + porta + caminho))
                .header("Content-Type", "application/json")
                .method(metodo, corpo == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(corpo, StandardCharsets.UTF_8));
        if (token != null) {
            b.header("Authorization", "Bearer " + token);
        }
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    @Test
    void contaORestanteEBloqueiaNa21() throws Exception {
        // o primeiro usuário vira admin; este teste precisa de um aluno comum
        Usuario primeiro = new Usuario();
        primeiro.setNome("Admin");
        primeiro.setEmail("admin-" + System.nanoTime() + "@qb.test");
        primeiro.setSenhaHash(SenhaHash.gerar("Test123456"));
        primeiro.setEmailVerificado(true);
        primeiro.setAdmin(true);
        usuarios.save(primeiro);

        String email = "free-" + System.nanoTime() + "@qb.test";
        Usuario u = new Usuario();
        u.setNome("Aluno Free");
        u.setEmail(email);
        u.setSenhaHash(SenhaHash.gerar("Test123456"));
        u.setEmailVerificado(true);
        usuarios.save(u);
        HttpResponse<String> login = chamar("POST", "/api/login",
                "{\"email\":\"" + email + "\",\"senha\":\"Test123456\"}", null);
        assertEquals(200, login.statusCode(), login.body());
        String token = mapper.readTree(login.body()).get("token").asString();

        Long id = questoes.findAll().getFirst().getId();
        for (int i = 1; i <= 20; i++) {
            HttpResponse<String> r = chamar("POST", "/api/questoes/" + id + "/responder", "{\"alternativa\":0}", token);
            assertEquals(200, r.statusCode(), r.body());
            JsonNode j = mapper.readTree(r.body());
            assertEquals(20 - i, j.get("restantesHoje").asInt(), "depois da resposta " + i);
        }
        HttpResponse<String> bloqueada = chamar("POST", "/api/questoes/" + id + "/responder", "{\"alternativa\":0}", token);
        assertEquals(429, bloqueada.statusCode());
        assertTrue(bloqueada.body().contains("Assine"), bloqueada.body());
    }
}
