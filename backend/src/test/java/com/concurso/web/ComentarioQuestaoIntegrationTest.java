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

/** Alunos comentam questoes e veem os comentarios uns dos outros. */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:comentarios;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
                "spring.jpa.hibernate.ddl-auto=create-drop",
                "concurso.seed.arquivo=questoes.json",
                "concurso.seed.extra-arquivo=",
                "concurso.seed.certames-arquivo=",
                "concurso.materiais.arquivo="
        })
class ComentarioQuestaoIntegrationTest {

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
    void comentarioGravadoFicaVisivelParaOutroAluno() throws Exception {
        String a = login(false);
        String b = login(false);
        String admin = login(true);
        Long id = questoes.findAll().get(0).getId();

        HttpResponse<String> r = chamar("POST", "/api/questoes/" + id + "/comentarios",
                "{\"texto\":\"Cuidado com o art. 5º, LVII.\"}", a);
        assertEquals(200, r.statusCode(), r.body());
        long comentarioId = mapper.readTree(r.body()).get("id").asLong();

        JsonNode lista = mapper.readTree(chamar("GET", "/api/questoes/" + id + "/comentarios", null, b).body());
        assertEquals(1, lista.size());
        assertEquals("Cuidado com o art. 5º, LVII.", lista.get(0).get("texto").asString());
        assertTrue(!lista.get(0).get("meu").asBoolean());
        assertTrue(!lista.get(0).get("podeApagar").asBoolean());

        assertEquals(400, chamar("POST", "/api/questoes/" + id + "/comentarios", "{\"texto\":\"  \"}", a).statusCode());
        assertEquals(400, chamar("DELETE", "/api/comentarios/" + comentarioId, null, b).statusCode(),
                "outro aluno não apaga o comentário");
        assertEquals(401, chamar("GET", "/api/questoes/" + id + "/comentarios", null, null).statusCode());

        assertEquals(200, chamar("DELETE", "/api/comentarios/" + comentarioId, null, admin).statusCode());
        assertEquals(0, mapper.readTree(chamar("GET", "/api/questoes/" + id + "/comentarios", null, a).body()).size());
    }

    @Test
    void respostaCurtidaEDenuncia() throws Exception {
        String a = login(false);
        String b = login(false);
        String admin = login(true);
        Long id = questoes.findAll().get(0).getId();
        String url = "/api/questoes/" + id + "/comentarios";

        long raiz = mapper.readTree(chamar("POST", url, "{\"texto\":\"Raiz\"}", a).body()).get("id").asLong();
        JsonNode resp = mapper.readTree(chamar("POST", url,
                "{\"texto\":\"Resposta\",\"respostaDe\":" + raiz + "}", b).body());
        long respId = resp.get("id").asLong();
        assertEquals(raiz, resp.get("respostaDe").asLong());
        // responder a uma resposta anexa ao comentário principal (um nível só)
        JsonNode neta = mapper.readTree(chamar("POST", url,
                "{\"texto\":\"Neta\",\"respostaDe\":" + respId + "}", a).body());
        assertEquals(raiz, neta.get("respostaDe").asLong());
        assertEquals(400, chamar("POST", url, "{\"texto\":\"x\",\"respostaDe\":999999}", a).statusCode());

        JsonNode lista = mapper.readTree(chamar("GET", url, null, a).body());
        assertEquals(3, lista.size());
        assertEquals("Raiz", lista.get(0).get("texto").asString());
        assertEquals("Resposta", lista.get(1).get("texto").asString());

        // curtir alterna; curtidas contam por aluno
        JsonNode c1 = mapper.readTree(chamar("POST", "/api/comentarios/" + raiz + "/curtir", "{}", b).body());
        assertEquals(1, c1.get("curtidas").asInt());
        assertTrue(c1.get("curtiu").asBoolean());
        mapper.readTree(chamar("POST", "/api/comentarios/" + raiz + "/curtir", "{}", a).body());
        JsonNode lb = mapper.readTree(chamar("GET", url, null, b).body());
        assertEquals(2, lb.get(0).get("curtidas").asInt());
        assertTrue(lb.get(0).get("curtiu").asBoolean());
        JsonNode c2 = mapper.readTree(chamar("POST", "/api/comentarios/" + raiz + "/curtir", "{}", b).body());
        assertEquals(1, c2.get("curtidas").asInt());
        assertTrue(!c2.get("curtiu").asBoolean());

        // denúncia: não do próprio comentário, nem duplicada; só o admin trata
        assertEquals(400, chamar("POST", "/api/comentarios/" + raiz + "/denunciar", "{}", a).statusCode());
        assertEquals(200, chamar("POST", "/api/comentarios/" + raiz + "/denunciar",
                "{\"motivo\":\"ofensivo\"}", b).statusCode());
        assertEquals(400, chamar("POST", "/api/comentarios/" + raiz + "/denunciar", "{}", b).statusCode());
        assertTrue(mapper.readTree(chamar("GET", url, null, b).body()).get(0).get("denunciado").asBoolean());
        assertEquals(403, chamar("GET", "/api/admin/comentarios/denuncias", null, b).statusCode());

        JsonNode fila = mapper.readTree(chamar("GET", "/api/admin/comentarios/denuncias", null, admin).body());
        assertEquals(1, fila.size());
        assertEquals("Raiz", fila.get(0).get("texto").asString());
        long denId = fila.get(0).get("id").asLong();
        assertEquals(400, chamar("POST", "/api/admin/comentarios/denuncias/" + denId,
                "{\"acao\":\"X\"}", admin).statusCode());
        assertEquals(200, chamar("POST", "/api/admin/comentarios/denuncias/" + denId,
                "{\"acao\":\"REMOVER\"}", admin).statusCode());
        // removeu o comentário e as respostas dele
        assertEquals(0, mapper.readTree(chamar("GET", url, null, a).body()).size());
        assertEquals(0, mapper.readTree(chamar("GET", "/api/admin/comentarios/denuncias", null, admin).body()).size());
    }

    @Test
    void descartarMantemComentarioEExclusaoDeContaLimpa() throws Exception {
        String a = login(false);
        String b = login(false);
        String admin = login(true);
        Long id = questoes.findAll().get(0).getId();
        String url = "/api/questoes/" + id + "/comentarios";

        long raiz = mapper.readTree(chamar("POST", url, "{\"texto\":\"Fica\"}", a).body()).get("id").asLong();
        chamar("POST", "/api/comentarios/" + raiz + "/denunciar", "{}", b);
        long denId = mapper.readTree(chamar("GET", "/api/admin/comentarios/denuncias", null, admin).body())
                .get(0).get("id").asLong();
        assertEquals(200, chamar("POST", "/api/admin/comentarios/denuncias/" + denId,
                "{\"acao\":\"DESCARTAR\"}", admin).statusCode());
        assertEquals(1, mapper.readTree(chamar("GET", url, null, b).body()).size());
        assertEquals(0, mapper.readTree(chamar("GET", "/api/admin/comentarios/denuncias", null, admin).body()).size());

        // b responde a "a"; ao excluir a conta de "a" sobra um marcador sem autor nem texto, e a resposta fica
        long re = mapper.readTree(chamar("POST", url, "{\"texto\":\"Re\",\"respostaDe\":" + raiz + "}", b)
                .body()).get("id").asLong();
        assertEquals(200, chamar("DELETE", "/api/conta", null, a).statusCode());
        JsonNode depois = mapper.readTree(chamar("GET", url, null, b).body());
        assertEquals(2, depois.size());
        assertTrue(depois.get(0).get("removido").asBoolean());
        assertEquals("Comentário removido pelo autor.", depois.get(0).get("texto").asString());
        assertEquals("Re", depois.get(1).get("texto").asString());
        assertEquals(400, chamar("POST", "/api/comentarios/" + raiz + "/curtir", "{}", b).statusCode());
        // apagada a última resposta, o marcador também some
        assertEquals(200, chamar("DELETE", "/api/comentarios/" + re, null, b).statusCode());
        assertEquals(0, mapper.readTree(chamar("GET", url, null, b).body()).size());
    }
}
