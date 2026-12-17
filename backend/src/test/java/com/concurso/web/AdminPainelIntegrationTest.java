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

/** Resumo e gestao de questoes do painel admin. */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:adminpainel;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
                "spring.jpa.hibernate.ddl-auto=create-drop",
                "concurso.seed.arquivo=questoes.json",
                "concurso.seed.extra-arquivo=",
                "concurso.seed.certames-arquivo=",
                "concurso.materiais.arquivo="
        })
class AdminPainelIntegrationTest {

    @LocalServerPort
    private int porta;

    @Autowired
    private ObjectMapper mapper;

    @Autowired
    private UsuarioRepository usuarios;

    @Autowired
    private QuestionRepository questoes;

    private final HttpClient http = HttpClient.newHttpClient();

    private String login(boolean admin) throws Exception {
        String email = (admin ? "adm-" : "aluno-") + System.nanoTime() + "@qb.test";
        Usuario u = new Usuario();
        u.setNome(admin ? "Admin" : "Aluno");
        u.setEmail(email);
        u.setSenhaHash(SenhaHash.gerar("Test123456"));
        u.setEmailVerificado(true);
        u.setAdmin(admin);
        usuarios.save(u);
        HttpResponse<String> r = chamar("POST", "/api/login",
                "{\"email\":\"" + email + "\",\"senha\":\"Test123456\"}", null);
        assertEquals(200, r.statusCode(), r.body());
        return mapper.readTree(r.body()).get("token").asString();
    }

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
    void resumoEBuscaSoParaAdmin() throws Exception {
        String aluno = login(false);
        String admin = login(true);
        assertEquals(403, chamar("GET", "/api/admin/resumo", null, aluno).statusCode());
        assertEquals(403, chamar("GET", "/api/admin/questoes", null, aluno).statusCode());

        JsonNode r = mapper.readTree(chamar("GET", "/api/admin/resumo", null, admin).body());
        assertTrue(r.get("alunos").asLong() >= 2);
        assertTrue(r.get("novos7").asLong() >= 2);
        assertTrue(r.get("questoesAtivas").asLong() > 0);
        assertEquals(0, r.get("receitaMensalCentavos").asLong());

        Long id = questoes.findAll().get(0).getId();
        JsonNode achada = mapper.readTree(chamar("GET", "/api/admin/questoes?q=" + id, null, admin).body());
        assertEquals(1, achada.size());
        assertEquals(id, achada.get(0).get("id").asLong());
        assertTrue(mapper.readTree(chamar("GET", "/api/admin/questoes?situacao=ATIVAS", null, admin).body()).size() > 1);

        // tirar do ar e devolver (o seed já traz questões inativas: compara antes e depois)
        int antes = mapper.readTree(chamar("GET", "/api/admin/questoes?situacao=INATIVAS", null, admin).body()).size();
        HttpResponse<String> off = chamar("POST", "/api/admin/questoes/" + id + "/ativa", "{\"ativa\":false}", admin);
        assertEquals(200, off.statusCode(), off.body());
        assertTrue(!mapper.readTree(off.body()).get("ativa").asBoolean());
        assertEquals(antes + 1,
                mapper.readTree(chamar("GET", "/api/admin/questoes?situacao=INATIVAS", null, admin).body()).size());
        assertEquals(200, chamar("POST", "/api/admin/questoes/" + id + "/ativa", "{\"ativa\":true}", admin).statusCode());
        assertEquals(400, chamar("POST", "/api/admin/questoes/9999999/ativa", "{\"ativa\":true}", admin).statusCode());
        assertEquals(403, chamar("POST", "/api/admin/questoes/" + id + "/ativa", "{\"ativa\":false}", aluno).statusCode());
    }
}
