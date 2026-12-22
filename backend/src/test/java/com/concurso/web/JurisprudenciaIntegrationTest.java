package com.concurso.web;

import com.concurso.domain.Usuario;
import com.concurso.repo.UsuarioRepository;
import com.concurso.service.SenhaHash;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Area de jurisprudencia: rota autenticada (padrao /api/**), filtros exatos, busca
 * textual, paginacao e agregacoes para os filtros da tela.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:jurisprudencia;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
                "spring.jpa.hibernate.ddl-auto=create-drop",
                "concurso.seed.arquivo=questoes.json",
                "concurso.seed.extra-arquivo=",
                "concurso.seed.certames-arquivo=",
                "concurso.materiais.arquivo=",
                "concurso.jurisprudencia.arquivo=classpath:jurisprudencia-teste.json"
        })
class JurisprudenciaIntegrationTest {

    @LocalServerPort
    private int porta;

    @Autowired
    private UsuarioRepository usuarios;

    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void semSessaoResponde401() throws Exception {
        assertEquals(401, chamar("/api/jurisprudencias", null).statusCode());
        assertEquals(401, chamar("/api/jurisprudencias/filtros", null).statusCode());
        assertEquals(401, chamar("/api/jurisprudencias/vitrine", null).statusCode());
    }

    @Test
    void listaCompletaOrdenadaPorTribunalTipoENumero() throws Exception {
        JsonNode pagina = json("/api/jurisprudencias", login());

        assertEquals(5, pagina.get("total").asLong(), "so' as vigentes mais cobradas");
        assertEquals(0, pagina.get("pagina").asInt());
        assertEquals(20, pagina.get("tamanho").asInt());
        assertEquals(1, pagina.get("totalPaginas").asInt());
        // ano desc (sem ano por ultimo); dentro do ano, tribunal, tipo e numero (2 antes de 10)
        assertEquals(List.of("100", "101", "10", "2", "1"), textos(pagina.get("itens"), "numeroTema"));
        JsonNode primeiro = pagina.get("itens").get(0);
        assertEquals("STJ", primeiro.get("tribunal").asString());
        assertEquals("tese_repetitivo", primeiro.get("tipo").asString());
        assertEquals(2020, primeiro.get("ano").asInt());
        assertTrue(primeiro.has("enunciado"));
        assertTrue(primeiro.has("situacao"));
        assertTrue(primeiro.has("dataAprovacaoPublicacao"));
        assertTrue(primeiro.has("fonteUrl"));
        assertTrue(primeiro.has("observacoes"));
    }

    @Test
    void filtrosExatosSaoCaseInsensitive() throws Exception {
        String token = login();

        assertEquals(4, total("/api/jurisprudencias?tribunal=stf", token));
        assertEquals(1, total("/api/jurisprudencias?tipo=SUMULA", token));
        assertEquals(1, total("/api/jurisprudencias?materia=" + codificar("direito penal"), token));
        assertEquals(0, total("/api/jurisprudencias?situacao=cancelada", token), "cancelada nao aparece");
        assertEquals(1, total("/api/jurisprudencias?ano=2008", token));
        assertEquals(0, total("/api/jurisprudencias?ano=1995", token), "fora das mais cobradas");
        assertEquals(1, total("/api/jurisprudencias?tribunal=STJ&situacao=vigente", token));
        assertEquals(0, total("/api/jurisprudencias?tribunal=STJ&situacao=tese_firmada", token));
    }

    @Test
    void buscaTextualEmEnunciadoNumeroEMateria() throws Exception {
        String token = login();

        assertEquals(1, total("/api/jurisprudencias?q=PRESCRICAO", token));
        assertEquals(0, total("/api/jurisprudencias?q=145", token), "sumula cancelada fica de fora");
        assertEquals(1, total("/api/jurisprudencias?q=101", token));
        assertEquals(1, total("/api/jurisprudencias?q=constitucional", token));
        // curinga de LIKE digitado pelo aluno e' texto, nao "tudo"
        assertEquals(0, total("/api/jurisprudencias?q=" + codificar("%"), token));
    }

    @Test
    void paginacaoEClampDoTamanho() throws Exception {
        String token = login();

        JsonNode ultima = json("/api/jurisprudencias?tamanho=3&pagina=1", token);
        assertEquals(5, ultima.get("total").asLong());
        assertEquals(2, ultima.get("totalPaginas").asInt());
        assertEquals(1, ultima.get("pagina").asInt());
        assertEquals(2, ultima.get("itens").size());
        assertEquals("1", ultima.get("itens").get(1).get("numeroTema").asString());

        JsonNode teto = json("/api/jurisprudencias?tamanho=500", token);
        assertEquals(100, teto.get("tamanho").asInt(), "tamanho maximo e' 100");
        assertEquals(5, teto.get("itens").size());
    }

    @Test
    void vitrineRespeitaLimiteESoTrazMaisCobradas() throws Exception {
        String token = login();
        Set<String> cobradas = new HashSet<>(textos(json("/api/jurisprudencias", token).get("itens"), "id"));

        assertEquals(cobradas.size(), json("/api/jurisprudencias/vitrine", token).size(), "padrao 18");
        JsonNode tres = json("/api/jurisprudencias/vitrine?quantidade=3", token);
        assertEquals(3, new HashSet<>(textos(tres, "id")).size(), "sem repetidos");
        assertTrue(cobradas.containsAll(textos(tres, "id")));
        assertTrue(tres.get(0).has("enunciado"));
        assertEquals(1, json("/api/jurisprudencias/vitrine?quantidade=0", token).size());
        List<String> todas = textos(json("/api/jurisprudencias/vitrine?quantidade=500", token), "id");
        assertEquals(cobradas, new HashSet<>(todas));
        assertEquals(cobradas.size(), todas.size());
    }

    @Test
    void filtrosAgregados() throws Exception {
        JsonNode filtros = json("/api/jurisprudencias/filtros", login());

        assertEquals(5, filtros.get("total").asLong());
        assertEquals(List.of("STF", "STJ"), textos(filtros.get("tribunais"), "valor"));
        assertEquals(4, filtros.get("tribunais").get(0).get("total").asLong());
        assertEquals(List.of("sumula", "sumula_vinculante",
                        "tese_repercussao_geral", "tese_repetitivo"),
                textos(filtros.get("tipos"), "valor"));
        // materias por total desc (empate por nome); materia nula nao entra
        assertEquals(List.of("Direito Administrativo", "Direito Constitucional", "Direito Penal"),
                textos(filtros.get("materias"), "valor"));
        assertEquals("vigente", filtros.get("situacoes").get(0).get("valor").asString());
        assertEquals(4, filtros.get("situacoes").get(0).get("total").asLong());
        assertEquals(List.of("2020", "2016", "2008", "2007"), textos(filtros.get("anos"), "valor"));
    }

    private long total(String caminho, String token) throws Exception {
        return json(caminho, token).get("total").asLong();
    }

    private JsonNode json(String caminho, String token) throws Exception {
        HttpResponse<String> resposta = chamar(caminho, token);
        assertEquals(200, resposta.statusCode(), resposta.body());
        return mapper.readTree(resposta.body());
    }

    private static List<String> textos(JsonNode itens, String campo) {
        List<String> valores = new ArrayList<>();
        itens.forEach(item -> valores.add(item.get(campo).asString()));
        return valores;
    }

    private static String codificar(String valor) {
        return URLEncoder.encode(valor, StandardCharsets.UTF_8);
    }

    private HttpResponse<String> chamar(String caminho, String token) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://localhost:" + porta + caminho))
                .header("Content-Type", "application/json")
                .GET();
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        return http.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private String login() throws Exception {
        String email = "aluno-" + System.nanoTime() + "@qb.test";
        Usuario usuario = new Usuario();
        usuario.setNome("Aluno Teste");
        usuario.setEmail(email);
        usuario.setSenhaHash(SenhaHash.gerar("Test123456"));
        usuario.setEmailVerificado(true);
        usuarios.save(usuario);
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + porta + "/api/login"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(
                        "{\"email\":\"" + email + "\",\"senha\":\"Test123456\"}", StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> resposta = http.send(request,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(200, resposta.statusCode(), resposta.body());
        return mapper.readTree(resposta.body()).get("token").asString();
    }
}
