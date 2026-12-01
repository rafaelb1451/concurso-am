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

/** Aluno reporta erro em questao; so' o admin ve e trata a fila. */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:reportes;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
                "spring.jpa.hibernate.ddl-auto=create-drop",
                "concurso.seed.arquivo=questoes.json",
                "concurso.seed.extra-arquivo=",
                "concurso.seed.certames-arquivo=",
                "concurso.materiais.arquivo="
        })
class ReporteQuestaoIntegrationTest {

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
    void alunoReportaEAdminTrata() throws Exception {
        String aluno = login(false);
        String admin = login(true);
        Long id = questoes.findAll().get(0).getId();

        HttpResponse<String> r = chamar("POST", "/api/questoes/" + id + "/reportar",
                "{\"motivo\":\"GABARITO\",\"descricao\":\"Acho que a correta é a C.\"}", aluno);
        assertEquals(200, r.statusCode(), r.body());

        HttpResponse<String> repetido = chamar("POST", "/api/questoes/" + id + "/reportar",
                "{\"motivo\":\"GABARITO\"}", aluno);
        assertEquals(400, repetido.statusCode(), "o mesmo aluno não reporta duas vezes a mesma questão aberta");

        assertEquals(400, chamar("POST", "/api/questoes/" + id + "/reportar",
                "{\"motivo\":\"INVENTADO\"}", aluno).statusCode());
        assertEquals(403, chamar("GET", "/api/admin/reportes", null, aluno).statusCode());

        HttpResponse<String> fila = chamar("GET", "/api/admin/reportes?status=ABERTO", null, admin);
        assertEquals(200, fila.statusCode(), fila.body());
        JsonNode lista = mapper.readTree(fila.body());
        assertEquals(1, lista.size());
        JsonNode item = lista.get(0);
        assertEquals("GABARITO", item.get("motivo").asString());
        assertEquals(id.longValue(), item.get("questaoId").asLong());
        assertTrue(item.get("enunciado").asString().length() > 10);

        assertEquals(200, chamar("POST", "/api/admin/reportes/" + item.get("id").asLong(),
                "{\"status\":\"RESOLVIDO\",\"resposta\":\"Gabarito conferido.\"}", admin).statusCode());
        assertEquals(0, mapper.readTree(chamar("GET", "/api/admin/reportes?status=ABERTO", null, admin).body()).size());
    }
}
