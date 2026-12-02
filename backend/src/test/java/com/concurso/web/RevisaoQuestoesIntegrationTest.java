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

/** Modo de revisao: acertei / errei / duvida, detalhe so' de questao respondida, refazer. */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:revisaoquestoes;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
                "spring.jpa.hibernate.ddl-auto=create-drop",
                "concurso.seed.arquivo=questoes.json",
                "concurso.seed.extra-arquivo=",
                "concurso.seed.certames-arquivo=",
                "concurso.materiais.arquivo="
        })
class RevisaoQuestoesIntegrationTest {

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
    void separaPorResultadoEDeixaRefazer() throws Exception {
        String aluno = login(false);
        String outro = login(false);
        var lista = questoes.findAll();
        var q1 = lista.get(0);
        var q2 = lista.get(1);
        var q3 = lista.get(2);
        int errada1 = q1.getCorreta() == 0 ? 1 : 0;

        // q1: errou e depois acertou (fica em ACERTEI, mas também em ERREI_ALGUMA_VEZ)
        assertEquals(200, chamar("POST", "/api/questoes/" + q1.getId() + "/responder", "{\"alternativa\":" + errada1 + "}", aluno).statusCode());
        assertEquals(200, chamar("POST", "/api/questoes/" + q1.getId() + "/responder", "{\"alternativa\":" + q1.getCorreta() + "}", aluno).statusCode());
        // q2: errou
        int errada2 = q2.getCorreta() == 0 ? 1 : 0;
        assertEquals(200, chamar("POST", "/api/questoes/" + q2.getId() + "/responder", "{\"alternativa\":" + errada2 + "}", aluno).statusCode());
        // q3: só marcou dúvida (ainda não respondeu)
        assertEquals(200, chamar("PUT", "/api/questoes/" + q3.getId() + "/duvida", "{\"duvida\":true}", aluno).statusCode());
        assertEquals(200, chamar("PUT", "/api/questoes/" + q2.getId() + "/duvida", "{\"duvida\":true}", aluno).statusCode());

        JsonNode pagina = mapper.readTree(chamar("GET", "/api/revisao-questoes", null, aluno).body());
        JsonNode c = pagina.get("contagens");
        assertEquals(3, c.get("todas").asInt());
        assertEquals(1, c.get("acertei").asInt());
        assertEquals(1, c.get("errei").asInt());
        assertEquals(2, c.get("duvida").asInt());
        assertEquals(2, c.get("erreiAlgumaVez").asInt());

        JsonNode erradas = mapper.readTree(chamar("GET", "/api/revisao-questoes?status=ERREI", null, aluno).body());
        assertEquals(1, erradas.get("total").asInt());
        assertEquals(q2.getId().longValue(), erradas.get("itens").get(0).get("questaoId").asLong());
        assertEquals(400, chamar("GET", "/api/revisao-questoes?status=QUALQUER", null, aluno).statusCode());
        assertEquals(400, chamar("GET", "/api/revisao-questoes?tamanho=500", null, aluno).statusCode());

        // detalhe revela gabarito só de questão respondida pelo próprio aluno
        JsonNode det = mapper.readTree(chamar("GET", "/api/revisao-questoes/" + q1.getId(), null, aluno).body());
        assertEquals(q1.getCorreta().intValue(), det.get("correta").asInt());
        assertEquals(2, det.get("tentativas").size());
        assertTrue(det.get("tentativas").get(0).get("acertou").asBoolean(), "mais recente primeiro");
        assertEquals(404, chamar("GET", "/api/revisao-questoes/" + q3.getId(), null, aluno).statusCode());
        assertEquals(404, chamar("GET", "/api/revisao-questoes/" + q1.getId(), null, outro).statusCode());
        assertEquals(0, mapper.readTree(chamar("GET", "/api/revisao-questoes", null, outro).body()).get("total").asInt());

        // estado inicial do botão "tive dúvida" numa sessão
        JsonNode marcadas = mapper.readTree(chamar("POST", "/api/questoes/duvidas",
                "{\"ids\":[" + q1.getId() + "," + q2.getId() + "," + q3.getId() + "]}", aluno).body());
        assertEquals(2, marcadas.get("ids").size());

        // refazer: devolve as questões sem gabarito
        HttpResponse<String> r = chamar("POST", "/api/revisao-questoes/refazer",
                "{\"status\":\"ERREI_ALGUMA_VEZ\",\"quantidade\":10}", aluno);
        assertEquals(200, r.statusCode(), r.body());
        JsonNode sessao = mapper.readTree(r.body());
        assertEquals(2, sessao.size());
        assertTrue(sessao.get(0).get("correta") == null, "sessão de refazer não traz gabarito");
        assertEquals(400, chamar("POST", "/api/revisao-questoes/refazer", "{\"quantidade\":0}", aluno).statusCode());

        // refez q2 e acertou: sai de ERREI
        chamar("POST", "/api/questoes/" + q2.getId() + "/responder", "{\"alternativa\":" + q2.getCorreta() + "}", aluno);
        assertEquals(0, mapper.readTree(chamar("GET", "/api/revisao-questoes?status=ERREI", null, aluno).body()).get("total").asInt());

        // desmarcar dúvida
        chamar("PUT", "/api/questoes/" + q2.getId() + "/duvida", "{\"duvida\":false}", aluno);
        assertEquals(1, mapper.readTree(chamar("GET", "/api/revisao-questoes?status=DUVIDA", null, aluno).body()).get("total").asInt());
        assertEquals(404, chamar("PUT", "/api/questoes/999999/duvida", "{\"duvida\":true}", aluno).statusCode());
    }
}
