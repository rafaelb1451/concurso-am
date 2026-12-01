package com.concurso.web;

import com.concurso.domain.Usuario;
import com.concurso.repo.UsuarioRepository;
import com.concurso.service.SenhaHash;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.annotation.DirtiesContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Teste de integracao da API real: sobe o contexto completo (controllers, JPA, seed) em uma
 * porta aleatoria e exercita os fluxos que o deploy precisa manter de pe'.
 *
 * <p>Usa o seed base (24 questoes) em um H2 em memoria, entao e' rapido e nao toca no banco local.</p>
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:api-integration;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
                "spring.jpa.hibernate.ddl-auto=create-drop",
                "concurso.seed.arquivo=questoes.json",
                "concurso.seed.extra-arquivo=",
                "concurso.seed.certames-arquivo=",
                "concurso.materiais.arquivo="
        })
class ApiIntegrationTest {

    @LocalServerPort
    private int porta;

    private String token;

    @Autowired
    private ObjectMapper mapper;

    @Autowired
    private UsuarioRepository usuarios;

    private final HttpClient http = HttpClient.newHttpClient();

    @BeforeEach
    void autenticar() throws Exception {
        if (usuarios.findByEmail("admin@qb.test").isEmpty()) {
            Usuario usuario = new Usuario();
            usuario.setNome("Administrador");
            usuario.setEmail("admin@qb.test");
            usuario.setSenhaHash(SenhaHash.gerar("Test123456"));
            usuario.setEmailVerificado(true);
            usuario.setAdmin(true);
            usuarios.save(usuario);
        }
        HttpResponse<String> login = chamarSemToken("POST", "/api/login",
                "{\"email\":\"admin@qb.test\",\"senha\":\"Test123456\"}");
        assertEquals(200, login.statusCode());
        JsonNode auth = mapper.readTree(login.body());
        token = auth.get("token").asString();
    }

    @Test
    void painelTopicosESimuladoRespondem() throws Exception {
        HttpResponse<String> concursos = chamar("GET", "/api/concursos", null);
        assertEquals(200, concursos.statusCode());
        JsonNode lista = mapper.readTree(concursos.body());
        assertEquals(3, lista.size());
        long todos = -1;
        for (JsonNode concurso : lista) {
            if ("TODOS".equals(concurso.get("id").asString())) {
                todos = concurso.get("total").asLong();
            }
        }
        assertEquals(24, todos, "o seed base tem 24 questoes");

        HttpResponse<String> topicos = chamar("GET", "/api/topicos?concurso=PM-AM", null);
        assertEquals(200, topicos.statusCode());
        JsonNode materias = mapper.readTree(topicos.body());
        assertTrue(materias.size() > 0);
        assertTrue(materias.get(0).has("materia"));
        assertTrue(materias.get(0).has("total"));

        HttpResponse<String> simulado = chamar("GET", "/api/simulado?concurso=PM-AM", null);
        assertEquals(200, simulado.statusCode());
        JsonNode prova = mapper.readTree(simulado.body());
        assertEquals(60, prova.get("totalPrevisto").asInt());
        assertTrue(prova.get("totalGerado").asInt() > 0);
    }

    @Test
    void gabaritoSoApareceDepoisDeResponder() throws Exception {
        HttpResponse<String> questoes = chamar("GET", "/api/questoes?concurso=PM-AM&quantidade=1", null);
        assertEquals(200, questoes.statusCode());
        JsonNode sessao = mapper.readTree(questoes.body());
        assertEquals(1, sessao.size());

        JsonNode questao = sessao.get(0);
        assertFalse(questao.has("correta"), "o gabarito nao pode ir na sessao de estudo");
        assertFalse(questao.has("explicacao"), "o comentario nao pode ir na sessao de estudo");
        assertTrue(questao.get("alternativas").size() >= 2);
        long id = questao.get("id").asLong();

        HttpResponse<String> resposta = chamar("POST", "/api/questoes/" + id + "/responder",
                "{\"alternativa\":0}");
        assertEquals(200, resposta.statusCode());
        JsonNode correcao = mapper.readTree(resposta.body());
        assertTrue(correcao.has("acertou"));
        assertTrue(correcao.has("gabarito"));
        assertTrue(correcao.has("correta"));

        HttpResponse<String> desempenho = chamar("GET", "/api/desempenho", null);
        assertEquals(200, desempenho.statusCode());
        assertTrue(mapper.readTree(desempenho.body()).get("respondidas").asLong() >= 1);

        HttpResponse<String> invalida = chamar("POST", "/api/questoes/" + id + "/responder",
                "{\"alternativa\":99}");
        assertEquals(400, invalida.statusCode());
        assertTrue(invalida.body().contains("Alternativa invalida"));
    }

    @Test
    void evolucaoRespondeDepoisDeResponderQuestao() throws Exception {
        HttpResponse<String> questoes = chamar("GET", "/api/questoes?concurso=PM-AM&quantidade=1", null);
        assertEquals(200, questoes.statusCode());
        long id = mapper.readTree(questoes.body()).get(0).get("id").asLong();

        chamar("POST", "/api/questoes/" + id + "/responder", "{\"alternativa\":0}");

        HttpResponse<String> evolucao = chamar("GET", "/api/evolucao?concurso=PM-AM", null);
        assertEquals(200, evolucao.statusCode());
        JsonNode corpo = mapper.readTree(evolucao.body());
        assertTrue(corpo.get("respondidas").asLong() >= 1);
        assertTrue(corpo.get("serie").isArray(), "a serie diaria deve ser uma lista");
        assertTrue(corpo.get("serie").size() >= 1, "deve haver ao menos um dia na serie");
    }

    @Test
    void assuntoFiltraMesmoSemMateria() throws Exception {
        HttpResponse<String> topicos = chamar("GET", "/api/topicos?concurso=TODOS", null);
        assertEquals(200, topicos.statusCode());
        String assunto = mapper.readTree(topicos.body()).get(0).get("assunto").asString();

        String url = "/api/questoes?assunto=" + URLEncoder.encode(assunto, StandardCharsets.UTF_8)
                + "&quantidade=5";
        HttpResponse<String> questoes = chamar("GET", url, null);
        assertEquals(200, questoes.statusCode());
        JsonNode sessao = mapper.readTree(questoes.body());
        assertTrue(sessao.size() > 0, "o filtro por assunto deve achar questoes sem materia");
        for (JsonNode q : sessao) {
            assertEquals(assunto, q.get("assunto").asString());
        }
    }

    @Test
    void importacaoRejeitaLinhasInvalidasSemAbortarOLote() throws Exception {
        String lote = """
                [
                  {"materia":"Língua Portuguesa","assunto":"Crase","origem":"AUTORAL",
                   "enunciado":"Questao autoral de teste sem fundamento cadastrado.",
                   "alternativas":["a","b"],"correta":0,"explicacao":"comentario"},
                  {"materia":"Língua Portuguesa","assunto":"Crase","origem":"MARCIANO",
                   "fundamento":"Art. 1","enunciado":"Questao com origem invalida no lote de teste.",
                   "alternativas":["a","b"],"correta":0,"explicacao":"comentario"},
                  {"materia":"Língua Portuguesa","assunto":"Crase","origem":"PROVA",
                   "enunciado":"Questao de prova com data de verificacao invalida.",
                   "alternativas":["a","b"],"correta":0,"verificadoEm":"31/12/2026"},
                  {"materia":"Língua Portuguesa","assunto":"Crase","origem":"PROVA",
                   "enunciado":"Questao de prova valida para importacao no lote de teste.",
                   "alternativas":["a","b"],"correta":0}
                ]
                """;

        HttpResponse<String> resposta = chamar("POST", "/api/importar", lote);
        assertEquals(200, resposta.statusCode());
        JsonNode relatorio = mapper.readTree(resposta.body());
        assertEquals(4, relatorio.get("recebidas").asInt());
        assertEquals(1, relatorio.get("importadas").asInt());
        assertEquals(3, relatorio.get("ignoradas").asInt());
        assertEquals(3, relatorio.get("erros").size());
    }

    @Test
    void errosHttpSaoPadronizadosESemDetalheInterno() throws Exception {
        HttpResponse<String> inexistente = chamar("GET", "/api/rota-inexistente", null);
        assertEquals(404, inexistente.statusCode());
        assertTrue(inexistente.body().contains("Recurso não encontrado"));

        HttpResponse<String> metodoErrado = chamar("POST", "/api/concursos", "{}");
        assertEquals(405, metodoErrado.statusCode());
        assertTrue(metodoErrado.body().contains("Método não suportado"));

        HttpResponse<String> malformado = chamar("POST", "/api/importar", "{");
        assertEquals(400, malformado.statusCode());
        assertTrue(malformado.body().contains("Corpo da requisição inválido"));
    }

    @Test
    void quantidadeDeQuestoesEhLimitadaNoServidor() throws Exception {
        HttpResponse<String> zero = chamar("GET", "/api/questoes?quantidade=0", null);
        assertEquals(200, zero.statusCode());
        assertEquals(1, mapper.readTree(zero.body()).size());

        HttpResponse<String> enorme = chamar("GET", "/api/questoes?quantidade=999", null);
        assertEquals(200, enorme.statusCode());
        JsonNode concursos = mapper.readTree(chamar("GET", "/api/concursos", null).body());
        long total = 0;
        for (JsonNode concurso : concursos) {
            if ("TODOS".equals(concurso.get("id").asString())) {
                total = concurso.get("total").asLong();
            }
        }
        assertEquals(Math.min(50, total), mapper.readTree(enorme.body()).size(),
                "o teto por requisicao e' 50");
    }

    @Test
    void bancasVemDoAgrupamentoDoBancoEFiltramQuestoes() throws Exception {
        HttpResponse<String> resposta = chamar("GET", "/api/bancas", null);
        assertEquals(200, resposta.statusCode());
        JsonNode bancas = mapper.readTree(resposta.body());
        assertEquals(1, bancas.size(), "o seed base so' tem FGV");
        assertEquals("FGV", bancas.get(0).get("banca").asString());
        assertEquals(24, bancas.get(0).get("questoes").asLong());

        HttpResponse<String> fgv = chamar("GET", "/api/questoes?banca=fgv&quantidade=5", null);
        assertEquals(200, fgv.statusCode());
        JsonNode questoes = mapper.readTree(fgv.body());
        assertEquals(5, questoes.size());
        for (JsonNode q : questoes) {
            assertEquals("FGV", q.get("banca").asString());
        }

        HttpResponse<String> nenhuma = chamar("GET", "/api/questoes?banca=CEBRASPE", null);
        assertEquals(200, nenhuma.statusCode());
        assertEquals(0, mapper.readTree(nenhuma.body()).size());

        HttpResponse<String> simulado = chamar("GET",
                "/api/simulado?concurso=TODOS&banca=FGV&quantidade=10", null);
        assertEquals(200, simulado.statusCode());
        JsonNode prova = mapper.readTree(simulado.body());
        assertEquals("TODOS", prova.get("concurso").asString());
        assertEquals(10, prova.get("totalPrevisto").asInt());
        assertEquals(10, prova.get("totalGerado").asInt());
        for (JsonNode q : prova.get("questoes")) {
            assertEquals("FGV", q.get("banca").asString());
        }

        HttpResponse<String> limitado = chamar("GET", "/api/simulado?concurso=TODOS&quantidade=60", null);
        assertEquals(200, limitado.statusCode());
        assertEquals(50, mapper.readTree(limitado.body()).get("totalPrevisto").asInt(),
                "quantidade do simulado e' limitada a 50");

        HttpResponse<String> desconhecido = chamar("GET", "/api/simulado?concurso=ZZ", null);
        assertEquals(400, desconhecido.statusCode());
    }

    @Test
    @DirtiesContext(methodMode = DirtiesContext.MethodMode.AFTER_METHOD)
    void importacaoAceitaCertameNovoComoCreaAm() throws Exception {
        String lote = """
                [
                  {"materia":"Legislação Institucional","assunto":"CREA-AM","origem":"AUTORAL",
                   "banca":"CREA-AM","fundamento":"Lei 5.194/1966, art. 1º",
                   "enunciado":"Questao autoral de teste sobre o registro no CREA-AM.",
                   "alternativas":["a","b"],"correta":0,
                   "explicacao":"Comentario de teste.","concursos":["CREA-AM"]}
                ]
                """;
        HttpResponse<String> importacao = chamar("POST", "/api/importar", lote);
        assertEquals(200, importacao.statusCode());
        assertEquals(1, mapper.readTree(importacao.body()).get("importadas").asInt());

        JsonNode concursos = mapper.readTree(chamar("GET", "/api/concursos", null).body());
        boolean achou = false;
        for (JsonNode concurso : concursos) {
            if ("CREA-AM".equals(concurso.get("id").asString())) {
                achou = true;
                assertEquals(1, concurso.get("total").asLong());
            }
        }
        assertTrue(achou, "o certame novo deve aparecer no agrupamento dinamico");

        HttpResponse<String> simulado = chamar("GET",
                "/api/simulado?concurso=CREA-AM&banca=CREA-AM&quantidade=5", null);
        assertEquals(200, simulado.statusCode());
        JsonNode prova = mapper.readTree(simulado.body());
        assertEquals("CREA-AM", prova.get("concurso").asString());
        assertEquals(5, prova.get("totalPrevisto").asInt());
        assertEquals(1, prova.get("totalGerado").asInt());
        assertEquals("CREA-AM", prova.get("questoes").get(0).get("banca").asString());

        HttpResponse<String> outraBanca = chamar("GET",
                "/api/simulado?concurso=CREA-AM&banca=FGV&quantidade=5", null);
        assertEquals(200, outraBanca.statusCode());
        assertEquals(0, mapper.readTree(outraBanca.body()).get("totalGerado").asInt(),
                "banca sem questoes no certame devolve prova vazia com aviso");
    }

    private HttpResponse<String> chamar(String metodo, String caminho, String corpo) throws Exception {
        return chamar(metodo, caminho, corpo, true);
    }

    private HttpResponse<String> chamarSemToken(String metodo, String caminho, String corpo) throws Exception {
        return chamar(metodo, caminho, corpo, false);
    }

    private HttpResponse<String> chamar(String metodo, String caminho, String corpo, boolean autenticado) throws Exception {
        HttpRequest.BodyPublisher publisher = corpo == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(corpo, StandardCharsets.UTF_8);
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://localhost:" + porta + caminho))
                .header("Content-Type", "application/json")
                .method(metodo, publisher);
        if (autenticado && token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        HttpRequest request = builder.build();
        return http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }
}
