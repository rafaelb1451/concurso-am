package com.concurso.web;

import com.concurso.domain.Edital;
import com.concurso.domain.Origem;
import com.concurso.domain.Question;
import com.concurso.domain.Usuario;
import com.concurso.repo.EditalRepository;
import com.concurso.repo.QuestionRepository;
import com.concurso.repo.UsuarioRepository;
import com.concurso.seed.QuestionPayload;
import com.concurso.service.SenhaHash;
import com.concurso.service.planejamento.EditalTopicosSync;
import org.junit.jupiter.api.BeforeEach;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Fluxo completo: edital verticalizado, progresso, plano, hoje, revisoes, estatisticas e LGPD. */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:planejamento;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
                "spring.jpa.hibernate.ddl-auto=create-drop",
                "concurso.seed.arquivo=questoes.json",
                "concurso.seed.extra-arquivo=",
                "concurso.seed.certames-arquivo=",
                "concurso.materiais.arquivo=",
                "concurso.editais.arquivo=",
                "concurso.lembretes.habilitado=false"
        })
class PlanejamentoIntegrationTest {

    private static final String CERTAME = "TESTE-PLAN";

    @LocalServerPort
    private int porta;

    @Autowired
    private ObjectMapper mapper;
    @Autowired
    private UsuarioRepository usuarios;
    @Autowired
    private QuestionRepository questoes;
    @Autowired
    private EditalRepository editais;
    @Autowired
    private EditalTopicosSync sync;
    @Autowired
    private com.concurso.service.planejamento.LembreteEstudoService lembretes;

    private final HttpClient http = HttpClient.newHttpClient();

    @BeforeEach
    void montarEdital() {
        if (editais.findByCertame(CERTAME).isPresent()) {
            return;
        }
        List<Question> lista = new ArrayList<>();
        String[][] conteudo = {
                {"Direito Penal", "Crimes contra a vida", "8"},
                {"Direito Penal", "Teoria do crime", "6"},
                {"Língua Portuguesa", "Crase", "5"},
                {"Língua Portuguesa", "Concordância", "5"},
                {"Língua Portuguesa", "Pontuação", "2"},
        };
        int n = 0;
        for (String[] c : conteudo) {
            for (int i = 0; i < Integer.parseInt(c[2]); i++) {
                Question q = new Question();
                q.setMateria(c[0]);
                q.setAssunto(c[1]);
                q.setOrigem(Origem.AUTORAL);
                q.setBanca("FGV");
                q.setEnunciado("Questão de planejamento número " + (++n) + " sobre " + c[1] + ".");
                q.setAlternativas(new ArrayList<>(List.of("A", "B", "C", "D", "E")));
                q.setCorreta(0);
                q.setDificuldade(2);
                q.setConcursos(new java.util.LinkedHashSet<>(Set.of(CERTAME)));
                q.setHash(QuestionPayload.hashDe(q.getEnunciado()));
                lista.add(q);
            }
        }
        questoes.saveAll(lista);
        Edital e = new Edital();
        e.setCertame(CERTAME);
        e.setTitulo("Polícia de Teste — Agente");
        e.setOrgao("Polícia de Teste");
        e.setCargo("Agente");
        e.setBanca("FGV");
        e.setArea(Edital.Area.POLICIAL);
        e.setEscolaridade(Edital.Escolaridade.SUPERIOR);
        e.setUf("AM");
        e = editais.save(e);
        sync.sincronizar(e);
    }

    private String login(boolean admin) throws Exception {
        String email = (admin ? "adm-" : "aluno-") + System.nanoTime() + "@qb.test";
        Usuario u = new Usuario();
        u.setNome(admin ? "Admin" : "Aluno");
        u.setEmail(email);
        u.setSenhaHash(SenhaHash.gerar("Test123456"));
        u.setEmailVerificado(true);
        u.setAdmin(admin);
        usuarios.save(u);
        HttpResponse<String> r = chamar("POST", "/api/login", "{\"email\":\"" + email + "\",\"senha\":\"Test123456\"}", null);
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

    private JsonNode json(HttpResponse<String> r) {
        assertEquals(200, r.statusCode(), r.body());
        return mapper.readTree(r.body());
    }

    @Test
    void catalogoEEstruturaSaoPublicosSemDadosDoAluno() throws Exception {
        JsonNode lista = json(chamar("GET", "/api/publico/editais?area=POLICIAL", null, null));
        JsonNode item = null;
        for (JsonNode e : lista) {
            if (CERTAME.equals(e.get("certame").asString())) item = e;
        }
        assertTrue(item != null, "edital aparece no catalogo");
        assertEquals("A_CONFIRMAR", item.get("situacao").asString());
        assertEquals(2, item.get("materias").asInt());
        assertEquals(0, json(chamar("GET", "/api/publico/editais?area=SAUDE&busca=teste", null, null)).size());

        JsonNode estrutura = json(chamar("GET", "/api/publico/editais/" + CERTAME, null, null));
        assertEquals("Direito Penal", estrutura.get("materias").get(0).get("materia").asString(),
                "materia com mais questoes vem primeiro");
        // Pontuacao (2 questoes) fica abaixo do minimo e entra em "demais assuntos"
        JsonNode portugues = estrutura.get("materias").get(1);
        assertEquals(3, portugues.get("totalTopicos").asInt());
        assertFalse(estrutura.get("planoAtivo").asBoolean());
        assertEquals(404, chamar("GET", "/api/publico/editais/NAO-EXISTE", null, null).statusCode());
        assertEquals(401, chamar("GET", "/api/editais/" + CERTAME, null, null).statusCode());
    }

    @Test
    void fluxoDoAluno() throws Exception {
        String aluno = login(false);
        String outro = login(false);

        // progresso tópico a tópico
        String chave = "direito-penal/crimes-contra-a-vida";
        JsonNode marcado = json(chamar("POST", "/api/editais/" + CERTAME + "/progresso",
                "{\"chave\":\"" + chave + "\",\"status\":\"ESTUDADO\"}", aluno));
        assertEquals(3, marcado.get("revisoesAgendadas").asInt(), "revisões de 1, 7 e 30 dias");
        assertEquals(400, chamar("POST", "/api/editais/" + CERTAME + "/progresso",
                "{\"chave\":\"x'; drop table\",\"status\":\"ESTUDADO\"}", aluno).statusCode());
        assertEquals(404, chamar("POST", "/api/editais/" + CERTAME + "/progresso",
                "{\"chave\":\"direito-penal/inexistente\",\"status\":\"ESTUDADO\"}", aluno).statusCode());
        assertEquals(400, chamar("POST", "/api/editais/" + CERTAME + "/progresso",
                "{\"chave\":\"" + chave + "\",\"status\":\"QUASE\"}", aluno).statusCode());

        JsonNode detalhe = json(chamar("GET", "/api/editais/" + CERTAME, null, aluno));
        assertEquals(1, detalhe.get("estudados").asInt());
        assertEquals(20, detalhe.get("percentual").asInt(), "1 de 5 tópicos");
        // o outro aluno não vê o progresso do primeiro
        assertEquals(0, json(chamar("GET", "/api/editais/" + CERTAME, null, outro)).get("estudados").asInt());

        // plano: validações
        assertEquals(400, chamar("PUT", "/api/plano-estudo", "{\"certame\":\"" + CERTAME
                + "\",\"minutosSemana\":[60,60],\"blocoMinutos\":60}", aluno).statusCode());
        assertEquals(400, chamar("PUT", "/api/plano-estudo", "{\"certame\":\"" + CERTAME
                + "\",\"minutosSemana\":[60,60,60,60,60,60,60],\"blocoMinutos\":10}", aluno).statusCode());
        assertEquals(400, chamar("PUT", "/api/plano-estudo", "{\"certame\":\"" + CERTAME
                + "\",\"minutosSemana\":[60,60,60,60,60,60,60],\"dificuldades\":{\"Química\":3}}", aluno).statusCode());
        assertEquals(404, chamar("GET", "/api/plano-estudo/hoje", null, aluno).statusCode(), "sem plano ainda");

        JsonNode plano = json(chamar("PUT", "/api/plano-estudo", "{\"certame\":\"" + CERTAME
                + "\",\"modo\":\"SEMANAL\",\"minutosSemana\":[120,120,120,120,120,120,120],\"blocoMinutos\":60,"
                + "\"dificuldades\":{\"Direito Penal\":3,\"Língua Portuguesa\":1},\"lembreteEmail\":true}", aluno));
        assertEquals(840, plano.get("minutosSemanais").asInt());
        assertTrue(json(chamar("GET", "/api/plano-estudo", null, aluno)).get("plano").isObject());
        assertTrue(json(chamar("GET", "/api/plano-estudo", null, outro)).get("plano").isNull());

        // lembrete diário: envia uma vez por dia com tarefa pendente (sem SMTP, o EmailService só registra no log)
        assertTrue(lembretes.enviarLembretes() >= 1);
        assertEquals(0, lembretes.enviarLembretes(), "não repete no mesmo dia");

        // hoje: tópico estudado hoje aparece concluído e desconta o tempo
        JsonNode hoje = json(chamar("GET", "/api/plano-estudo/hoje", null, aluno));
        assertEquals(36, hoje.get("minutosFeitos").asInt(), "60% do bloco (a teoria); as questões do tópico seguem pendentes");
        JsonNode tarefas = hoje.get("tarefas");
        assertTrue(tarefas.get(0).get("concluida").asBoolean());
        String proxima = null;
        for (JsonNode t : tarefas) {
            if (!t.get("concluida").asBoolean() && "TEORIA".equals(t.get("tipo").asString())) {
                proxima = t.get("chave").asString();
                break;
            }
        }
        assertTrue(proxima != null, "há um próximo bloco de teoria para hoje");
        json(chamar("POST", "/api/plano-estudo/topicos/concluir", "{\"chave\":\"" + proxima + "\"}", aluno));
        assertEquals(2, json(chamar("GET", "/api/editais/" + CERTAME, null, aluno)).get("estudados").asInt());

        JsonNode cronograma = json(chamar("GET", "/api/plano-estudo/cronograma?dias=10", null, aluno));
        assertEquals(10, cronograma.get("dias").size());
        assertEquals(3, cronograma.get("topicosPendentes").asInt());
        assertFalse(cronograma.get("previsaoConclusao").isNull());
        assertEquals(400, chamar("GET", "/api/plano-estudo/cronograma?dias=500", null, aluno).statusCode());
        // a revisão de 24 h do tópico de hoje aparece amanhã
        boolean revisaoAmanha = false;
        for (JsonNode t : cronograma.get("dias").get(1).get("tarefas")) {
            if ("REVISAO".equals(t.get("tipo").asString()) && chave.equals(t.get("chave").asString())) {
                revisaoAmanha = true;
                assertFalse(t.get("revisaoId").isNull(), "revisão real (gravada) tem id");
                // outro aluno não conclui a revisão alheia
                assertEquals(404, chamar("POST", "/api/revisoes/" + t.get("revisaoId").asLong() + "/concluir",
                        null, outro).statusCode());
                json(chamar("POST", "/api/revisoes/" + t.get("revisaoId").asLong() + "/concluir", null, aluno));
            }
        }
        assertTrue(revisaoAmanha);

        // sessão cronometrada
        json(chamar("POST", "/api/plano-estudo/sessoes",
                "{\"materia\":\"Direito Penal\",\"duracaoSegundos\":1800,\"tipo\":\"TEORIA\",\"chave\":\"" + chave + "\"}", aluno));
        assertEquals(400, chamar("POST", "/api/plano-estudo/sessoes",
                "{\"duracaoSegundos\":1800,\"tipo\":\"DORMIR\"}", aluno).statusCode());

        JsonNode est = json(chamar("GET", "/api/plano-estudo/estatisticas", null, aluno));
        assertEquals(40, est.get("percentual").asInt());
        assertEquals(840, est.get("metaSemanalMinutos").asInt());
        assertEquals(30, est.get("minutosTotais").asInt());
        assertEquals(1, est.get("sequenciaDias").asInt());
        assertEquals(1, est.get("revisoesFeitas").asInt());

        // modo ciclo
        JsonNode ciclo = json(chamar("PUT", "/api/plano-estudo", "{\"certame\":\"" + CERTAME
                + "\",\"modo\":\"CICLO\",\"minutosSemana\":[60,0,60,0,60,0,0],\"blocoMinutos\":50}", aluno));
        assertTrue(ciclo.get("ciclo").size() >= 2);

        // LGPD: exportação inclui o planejamento
        JsonNode dados = json(chamar("GET", "/api/usuario/dados", null, aluno));
        assertTrue(dados.get("planoEstudo").isObject());
        assertEquals(2, dados.get("progressoEdital").size());

        json(chamar("DELETE", "/api/plano-estudo", null, aluno));
        assertTrue(json(chamar("GET", "/api/plano-estudo", null, aluno)).get("plano").isNull());
    }

    @Test
    void soAdminAtualizaSituacaoEDatas() throws Exception {
        String aluno = login(false);
        String admin = login(true);
        String corpo = "{\"situacao\":\"ABERTO\",\"inscricoesInicio\":\"2026-01-01\",\"inscricoesFim\":\"2099-12-31\","
                + "\"vagas\":120,\"remuneracao\":\"R$ 5.000,00\",\"linkOficial\":\"https://exemplo.gov.br/edital\"}";
        assertEquals(403, chamar("PUT", "/api/admin/editais/" + CERTAME, corpo, aluno).statusCode());
        JsonNode r = json(chamar("PUT", "/api/admin/editais/" + CERTAME, corpo, admin));
        assertEquals("ABERTO", r.get("situacao").asString());
        assertEquals(400, chamar("PUT", "/api/admin/editais/" + CERTAME,
                "{\"linkOficial\":\"javascript:alert(1)\"}", admin).statusCode());
        assertEquals(400, chamar("PUT", "/api/admin/editais/" + CERTAME,
                "{\"inscricoesInicio\":\"2026-02-01\",\"inscricoesFim\":\"2026-01-01\"}", admin).statusCode());
        JsonNode abertos = json(chamar("GET", "/api/publico/editais?situacao=ABERTO", null, null));
        assertTrue(abertos.size() >= 1);
        assertEquals(403, chamar("POST", "/api/admin/editais/" + CERTAME + "/sincronizar", null, aluno).statusCode());
        assertEquals(200, chamar("POST", "/api/admin/editais/" + CERTAME + "/sincronizar", null, admin).statusCode());
    }
}
