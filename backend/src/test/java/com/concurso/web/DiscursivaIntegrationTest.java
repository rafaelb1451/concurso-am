package com.concurso.web;

import com.concurso.domain.Assinatura;
import com.concurso.domain.AssinaturaCertame;
import com.concurso.domain.DiscursivaResposta;
import com.concurso.domain.DiscursivaTema;
import com.concurso.domain.Plano;
import com.concurso.domain.StatusAssinatura;
import com.concurso.domain.Usuario;
import com.concurso.repo.AssinaturaCertameRepository;
import com.concurso.repo.AssinaturaRepository;
import com.concurso.repo.DiscursivaCriterioRepository;
import com.concurso.repo.DiscursivaNotaRepository;
import com.concurso.repo.DiscursivaRespostaRepository;
import com.concurso.repo.DiscursivaTemaRepository;
import com.concurso.repo.PlanoRepository;
import com.concurso.repo.UsuarioRepository;
import com.concurso.seed.DiscursivaSeeder;
import com.concurso.service.DeepSeekService;
import com.concurso.service.ExclusaoContaService;
import com.concurso.service.SenhaHash;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Treino de discursiva de ponta a ponta contra H2 real: fluxo do aluno, limites por plano,
 * escopo por certame, isolamento entre alunos, correção por IA e exclusão de conta.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:discursiva;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
                "spring.jpa.hibernate.ddl-auto=create-drop",
                "concurso.seed.arquivo=questoes.json",
                "concurso.seed.extra-arquivo=",
                "concurso.seed.certames-arquivo=",
                "concurso.materiais.arquivo=",
                "concurso.discursiva.free-por-semana=2"
        })
class DiscursivaIntegrationTest {

    private static final String TEXTO = "A proteção de dados pessoais na administração pública exige finalidade, "
            + "necessidade e transparência, sob a fiscalização da autoridade nacional.";

    @LocalServerPort
    private int porta;

    @Autowired
    private ObjectMapper mapper;
    @Autowired
    private UsuarioRepository usuarios;
    @Autowired
    private PlanoRepository planos;
    @Autowired
    private AssinaturaRepository assinaturas;
    @Autowired
    private AssinaturaCertameRepository certames;
    @Autowired
    private DiscursivaTemaRepository temas;
    @Autowired
    private DiscursivaCriterioRepository criterios;
    @Autowired
    private DiscursivaRespostaRepository respostas;
    @Autowired
    private DiscursivaNotaRepository notas;
    @Autowired
    private DiscursivaSeeder seeder;
    @Autowired
    private ExclusaoContaService exclusao;
    @Autowired
    private com.concurso.service.DadosPessoaisService dadosPessoais;

    @MockitoBean
    private DeepSeekService ia;

    private final HttpClient http = HttpClient.newHttpClient();
    private int ips = 1;

    /** Aluno de teste com a sessão já aberta. */
    private record Aluno(Usuario usuario, String token) {
    }

    @Test
    void semSessaoResponde401() throws Exception {
        assertEquals(401, chamar(null, "GET", "/api/discursiva/certames", null).statusCode());
        assertEquals(401, chamar(null, "GET", "/api/discursiva/temas?certame=ANPD", null).statusCode());
        assertEquals(401, chamar(null, "POST", "/api/discursiva/temas/1/respostas", "{\"texto\":\"x\"}")
                .statusCode());
    }

    @Test
    void seedEIdempotenteECriaOsTemasDaAnpd() throws Exception {
        long antes = temas.count();
        assertEquals(28, antes, "tema do arquivo recusado pelo seeder?");
        seeder.run(new DefaultApplicationArguments());
        assertEquals(antes, temas.count());
        List<DiscursivaTema> anpd = temas.findByAtivoTrueOrderByCertameAscOrdemAscIdAsc().stream()
                .filter(t -> t.getCertame().equals("ANPD")).toList();
        assertTrue(anpd.stream().anyMatch(t -> t.getTipo().equals(DiscursivaTema.REDACAO)));
        for (String formacao : List.of("DIREITO", "TI", "DADOS_REGULACAO", "QUALQUER")) {
            assertTrue(anpd.stream().anyMatch(t -> formacao.equals(t.getFormacao())), formacao);
        }
        for (DiscursivaTema t : anpd) {
            int soma = criterios.findByTemaIdOrderByOrdemAsc(t.getId()).stream()
                    .mapToInt(c -> c.getPontosMax()).sum();
            assertEquals(t.getPontuacaoMaxima(), soma, t.getCodigo());
        }
    }

    @Test
    void fluxoCompletoDoAlunoComEspelhoSoDepoisDoEnvio() throws Exception {
        Aluno a = novoAluno();
        Long temaId = primeiroTema(a, "REDACAO");

        JsonNode tema = json(chamar(a, "GET", "/api/discursiva/temas/" + temaId, null), 200);
        assertTrue(tema.get("enunciado").asString().length() > 50);
        assertFalse(tema.toString().contains("respostaModelo"), "tema não pode trazer o espelho");
        assertFalse(tema.toString().contains("\"fundamento\""));
        assertFalse(tema.toString().contains("\"criterios\""));
        assertTrue(tema.get("rascunho").isNull());

        JsonNode rascunho = json(chamar(a, "PUT", "/api/discursiva/temas/" + temaId + "/rascunho",
                corpo(TEXTO, 120)), 200);
        assertEquals("RASCUNHO", rascunho.get("resumo").get("status").asString());
        assertTrue(rascunho.get("espelho").isNull(), "rascunho não revela o espelho");

        // reabrir devolve o rascunho
        tema = json(chamar(a, "GET", "/api/discursiva/temas/" + temaId, null), 200);
        assertEquals(TEXTO, tema.get("rascunho").get("texto").asString());

        // espelho recusado antes do envio
        long rascunhoId = rascunho.get("resumo").get("id").asLong();
        assertEquals(400, chamar(a, "PUT", "/api/discursiva/respostas/" + rascunhoId + "/autoavaliacao",
                "{\"notas\":[]}").statusCode());

        JsonNode enviada = json(chamar(a, "POST", "/api/discursiva/temas/" + temaId + "/respostas",
                corpo(TEXTO, 300)), 200);
        assertEquals(rascunhoId, enviada.get("resumo").get("id").asLong(), "o envio promove o rascunho");
        assertEquals("ENVIADA", enviada.get("resumo").get("status").asString());
        assertEquals(2, enviada.get("resumo").get("linhas").asInt());
        JsonNode espelho = enviada.get("espelho");
        assertNotNull(espelho);
        assertTrue(espelho.get("respostaModelo").asString().length() > 100);
        assertTrue(espelho.get("criterios").size() >= 4);

        // autoavaliação: nota acima do peso, critério faltando e critério alheio são recusados
        JsonNode criterios = espelho.get("criterios");
        long primeiro = criterios.get(0).get("id").asLong();
        int max = criterios.get(0).get("pontosMax").asInt();
        assertEquals(400, chamar(a, "PUT", "/api/discursiva/respostas/" + rascunhoId + "/autoavaliacao",
                notasJson(criterios, max + 1)).statusCode());
        assertEquals(400, chamar(a, "PUT", "/api/discursiva/respostas/" + rascunhoId + "/autoavaliacao",
                "{\"notas\":[{\"criterioId\":" + primeiro + ",\"nota\":1}]}").statusCode());
        assertEquals(400, chamar(a, "PUT", "/api/discursiva/respostas/" + rascunhoId + "/autoavaliacao",
                "{\"notas\":[{\"criterioId\":999999,\"nota\":1}]}").statusCode());

        JsonNode avaliada = json(chamar(a, "PUT", "/api/discursiva/respostas/" + rascunhoId + "/autoavaliacao",
                notasJson(criterios, -1)), 200);
        int esperado = 0;
        for (JsonNode c : criterios) {
            esperado += c.get("pontosMax").asInt();
        }
        assertEquals(esperado, avaliada.get("resumo").get("notaTotal").asInt());
        assertEquals(criterios.size(), avaliada.get("notas").size());

        JsonNode historico = json(chamar(a, "GET", "/api/discursiva/respostas?temaId=" + temaId, null), 200);
        assertEquals(1, historico.size());
        assertEquals(esperado, historico.get(0).get("notaTotal").asInt());
        assertTrue(historico.toString().contains("\"pontuacaoMaxima\":20"));

        JsonNode lista = json(chamar(a, "GET", "/api/discursiva/temas?certame=ANPD", null), 200);
        JsonNode resumo = null;
        for (JsonNode t : lista) {
            if (t.get("id").asLong() == temaId) {
                resumo = t;
            }
        }
        assertNotNull(resumo);
        assertEquals(1, resumo.get("tentativas").asInt());
        assertEquals(esperado, resumo.get("melhorNota").asInt());
        assertFalse(lista.toString().contains("respostaModelo"));
    }

    @Test
    void textoMuitoCurtoOuGrandeDemaisERecusado() throws Exception {
        Aluno a = novoAluno();
        Long temaId = primeiroTema(a, "REDACAO");
        assertEquals(400, chamar(a, "POST", "/api/discursiva/temas/" + temaId + "/respostas",
                corpo("curto", 1)).statusCode());
        assertEquals(400, chamar(a, "PUT", "/api/discursiva/temas/" + temaId + "/rascunho",
                corpo("x".repeat(6001), 1)).statusCode());
        assertEquals(400, chamar(a, "PUT", "/api/discursiva/temas/" + temaId + "/rascunho",
                corpo("x".repeat(12001), 1)).statusCode());
        assertEquals(404, chamar(a, "GET", "/api/discursiva/temas/987654", null).statusCode());
    }

    @Test
    void freeEnviaDuasPorSemanaERascunhoNaoConta() throws Exception {
        Aluno a = novoAluno();
        Long temaId = primeiroTema(a, "REDACAO");
        JsonNode acesso = json(chamar(a, "GET", "/api/discursiva/acesso", null), 200);
        assertEquals(2, acesso.get("limiteSemanal").asInt());
        assertEquals(2, acesso.get("restantesSemana").asInt());

        for (int i = 0; i < 5; i++) {
            assertEquals(200, chamar(a, "PUT", "/api/discursiva/temas/" + temaId + "/rascunho",
                    corpo(TEXTO + i, 10)).statusCode());
        }
        long primeira = json(chamar(a, "POST", "/api/discursiva/temas/" + temaId + "/respostas",
                corpo(TEXTO, 10)), 200).get("resumo").get("id").asLong();
        assertEquals(200, chamar(a, "POST", "/api/discursiva/temas/" + temaId + "/respostas",
                corpo(TEXTO + " segunda", 10)).statusCode());

        HttpResponse<String> terceira = chamar(a, "POST", "/api/discursiva/temas/" + temaId + "/respostas",
                corpo(TEXTO + " terceira", 10));
        assertEquals(429, terceira.statusCode(), terceira.body());
        assertTrue(terceira.body().contains("limite"), terceira.body());

        // apagar a resposta enviada NÃO devolve a cota
        assertEquals(204, chamar(a, "DELETE", "/api/discursiva/respostas/" + primeira, null).statusCode());
        assertEquals(429, chamar(a, "POST", "/api/discursiva/temas/" + temaId + "/respostas",
                corpo(TEXTO + " quarta", 10)).statusCode());
        // ...mas o texto some de verdade
        DiscursivaResposta lapide = respostas.findById(primeira).orElseThrow();
        assertEquals("", lapide.getTexto());
        assertEquals(404, chamar(a, "GET", "/api/discursiva/respostas/" + primeira, null).statusCode());
        assertEquals(1, json(chamar(a, "GET", "/api/discursiva/respostas", null), 200).size());

        acesso = json(chamar(a, "GET", "/api/discursiva/acesso", null), 200);
        assertEquals(0, acesso.get("restantesSemana").asInt());
    }

    @Test
    void enviosSimultaneosNaoFuramOLimiteSemanal() throws Exception {
        Aluno a = novoAluno();
        Long temaId = primeiroTema(a, "REDACAO");
        var executor = java.util.concurrent.Executors.newFixedThreadPool(6);
        try {
            List<java.util.concurrent.Callable<Integer>> envios = new java.util.ArrayList<>();
            for (int i = 0; i < 6; i++) {
                String texto = TEXTO + " simultaneo " + i;
                envios.add(() -> chamar(a, "POST", "/api/discursiva/temas/" + temaId + "/respostas",
                        corpo(texto, 10)).statusCode());
            }
            int aceitos = 0;
            for (var f : executor.invokeAll(envios)) {
                aceitos += f.get() == 200 ? 1 : 0;
            }
            assertEquals(2, aceitos);
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void planoPagoSoAbreOsCertamesContratadosESemLimiteDeEnvios() throws Exception {
        Aluno basico = novoAluno();
        assinar(basico, Plano.BASICO, "PM-AM");
        Long temaId = temas.findByAtivoTrueOrderByCertameAscOrdemAscIdAsc().stream()
                .filter(t -> t.getCertame().equals("ANPD")).findFirst().orElseThrow().getId();

        assertEquals(403, chamar(basico, "GET", "/api/discursiva/temas?certame=ANPD", null).statusCode());
        assertEquals(403, chamar(basico, "GET", "/api/discursiva/temas/" + temaId, null).statusCode());
        assertEquals(403, chamar(basico, "PUT", "/api/discursiva/temas/" + temaId + "/rascunho",
                corpo(TEXTO, 1)).statusCode());
        assertEquals(403, chamar(basico, "POST", "/api/discursiva/temas/" + temaId + "/respostas",
                corpo(TEXTO, 1)).statusCode());
        JsonNode certames = json(chamar(basico, "GET", "/api/discursiva/certames", null), 200);
        for (JsonNode c : certames) {
            assertEquals(c.get("certame").asString().equals("PM-AM"), c.get("liberado").asBoolean());
        }
        assertTrue(json(chamar(basico, "GET", "/api/discursiva/acesso", null), 200)
                .get("limiteSemanal").isNull());

        Aluno anpd = novoAluno();
        assinar(anpd, Plano.BASICO, "ANPD");
        assertEquals(200, chamar(anpd, "GET", "/api/discursiva/temas?certame=ANPD", null).statusCode());
        for (int i = 0; i < 4; i++) {
            assertEquals(200, chamar(anpd, "POST", "/api/discursiva/temas/" + temaId + "/respostas",
                    corpo(TEXTO + i, 1)).statusCode(), "envio " + i);
        }
        assertEquals(4, json(chamar(anpd, "GET", "/api/discursiva/respostas", null), 200).size());
    }

    @Test
    void alunoNaoLeNemAlteraRespostaDeOutro() throws Exception {
        Aluno dona = novoAluno();
        Aluno intruso = novoAluno();
        Long temaId = primeiroTema(dona, "REDACAO");
        JsonNode enviada = json(chamar(dona, "POST", "/api/discursiva/temas/" + temaId + "/respostas",
                corpo(TEXTO, 1)), 200);
        long id = enviada.get("resumo").get("id").asLong();
        JsonNode criterios = enviada.get("espelho").get("criterios");
        JsonNode rascunhoDona = json(chamar(dona, "PUT", "/api/discursiva/temas/" + temaId + "/rascunho",
                corpo("rascunho secreto da dona do texto", 1)), 200);
        long rascunhoId = rascunhoDona.get("resumo").get("id").asLong();

        for (long alvo : new long[]{id, rascunhoId}) {
            assertEquals(404, chamar(intruso, "GET", "/api/discursiva/respostas/" + alvo, null).statusCode());
            assertEquals(404, chamar(intruso, "PUT", "/api/discursiva/respostas/" + alvo + "/autoavaliacao",
                    notasJson(criterios, -1)).statusCode());
            assertEquals(404, chamar(intruso, "POST", "/api/discursiva/respostas/" + alvo + "/correcao-ia", null)
                    .statusCode());
            assertEquals(404, chamar(intruso, "DELETE", "/api/discursiva/respostas/" + alvo, null).statusCode());
        }
        // o intruso nem vê o rascunho alheio ao abrir o mesmo tema, nem o histórico
        JsonNode meuTema = json(chamar(intruso, "GET", "/api/discursiva/temas/" + temaId, null), 200);
        assertTrue(meuTema.get("rascunho").isNull());
        assertEquals(0, json(chamar(intruso, "GET", "/api/discursiva/respostas?temaId=" + temaId, null), 200).size());
        assertTrue(respostas.findById(id).isPresent(), "a resposta da dona continua intacta");
        verify(ia, never()).completar(anyString(), anyString(), anyInt());
    }

    @Test
    void correcaoPorIaSoNoPlusComCotaDoTutorEErroDoProvedorSoNoLog() throws Exception {
        when(ia.completar(anyString(), anyString(), anyInt())).thenReturn("Critério 1: nota 5. Boa tese.");

        Aluno free = novoAluno();
        Long temaId = primeiroTema(free, "REDACAO");
        long idFree = json(chamar(free, "POST", "/api/discursiva/temas/" + temaId + "/respostas",
                corpo(TEXTO, 1)), 200).get("resumo").get("id").asLong();
        HttpResponse<String> negada = chamar(free, "POST", "/api/discursiva/respostas/" + idFree + "/correcao-ia", null);
        assertEquals(403, negada.statusCode(), negada.body());
        assertTrue(negada.body().contains("Plus"));

        Aluno basico = novoAluno();
        assinar(basico, Plano.BASICO, "ANPD");
        long idBasico = json(chamar(basico, "POST", "/api/discursiva/temas/" + temaId + "/respostas",
                corpo(TEXTO, 1)), 200).get("resumo").get("id").asLong();
        assertEquals(403, chamar(basico, "POST", "/api/discursiva/respostas/" + idBasico + "/correcao-ia", null)
                .statusCode());
        verify(ia, never()).completar(anyString(), anyString(), anyInt());

        Aluno plus = novoAluno();
        assinar(plus, Plano.PLUS, "ANPD", "PM-AM");
        assertTrue(json(chamar(plus, "GET", "/api/discursiva/acesso", null), 200).get("correcaoIa").asBoolean());
        // rascunho não pode ser corrigido
        long rascunho = json(chamar(plus, "PUT", "/api/discursiva/temas/" + temaId + "/rascunho",
                corpo(TEXTO, 1)), 200).get("resumo").get("id").asLong();
        assertEquals(400, chamar(plus, "POST", "/api/discursiva/respostas/" + rascunho + "/correcao-ia", null)
                .statusCode());
        long enviada = json(chamar(plus, "POST", "/api/discursiva/temas/" + temaId + "/respostas",
                corpo(TEXTO, 1)), 200).get("resumo").get("id").asLong();
        JsonNode corrigida = json(chamar(plus, "POST", "/api/discursiva/respostas/" + enviada + "/correcao-ia", null), 200);
        assertEquals("Critério 1: nota 5. Boa tese.", corrigida.get("correcaoIa").asString());
        assertEquals(1, json(chamar(plus, "GET", "/api/uso-tutor", null), 200).get("usado").asInt(),
                "a correção consome a cota do Tutor");

        // erro do provedor: mensagem genérica, sem detalhe, e a cota não é gasta
        when(ia.completar(anyString(), anyString(), anyInt()))
                .thenThrow(new IllegalStateException("DeepSeek 401 Bearer sk-segredo-123"));
        HttpResponse<String> falha = chamar(plus, "POST", "/api/discursiva/respostas/" + enviada + "/correcao-ia", null);
        assertEquals(502, falha.statusCode());
        assertFalse(falha.body().contains("sk-segredo"), falha.body());
        assertFalse(falha.body().contains("DeepSeek"), falha.body());
        assertEquals(1, json(chamar(plus, "GET", "/api/uso-tutor", null), 200).get("usado").asInt());
    }

    @Test
    void excluirContaApagaRespostasENotas() throws Exception {
        Aluno a = novoAluno();
        Long temaId = primeiroTema(a, "REDACAO");
        JsonNode enviada = json(chamar(a, "POST", "/api/discursiva/temas/" + temaId + "/respostas",
                corpo(TEXTO, 1)), 200);
        long id = enviada.get("resumo").get("id").asLong();
        json(chamar(a, "PUT", "/api/discursiva/respostas/" + id + "/autoavaliacao",
                notasJson(enviada.get("espelho").get("criterios"), -1)), 200);
        chamar(a, "PUT", "/api/discursiva/temas/" + temaId + "/rascunho", corpo("outro rascunho de teste", 1));
        assertTrue(notas.findByRespostaId(id).size() > 0);

        // a exportação (LGPD) leva os textos do aluno
        assertTrue(dadosPessoais.exportar(a.usuario().getId()).get("discursiva").toString()
                .contains("outro rascunho de teste"));

        exclusao.excluir(a.usuario().getId());

        assertEquals(0, respostas.findByUsuarioIdAndStatusOrderByEnviadaEmDescIdDesc(a.usuario().getId(),
                "ENVIADA").size());
        assertEquals(0, respostas.findByUsuarioIdAndTemaIdOrderByCriadaEmDescIdDesc(a.usuario().getId(), temaId)
                .size());
        assertEquals(0, notas.findByRespostaId(id).size());
        assertNull(respostas.findById(id).orElse(null));
    }

    // ------------------------------------------------------------------

    private Long primeiroTema(Aluno a, String tipo) throws Exception {
        JsonNode lista = json(chamar(a, "GET", "/api/discursiva/temas?certame=ANPD", null), 200);
        for (JsonNode t : lista) {
            if (t.get("tipo").asString().equals(tipo)) {
                return t.get("id").asLong();
            }
        }
        throw new AssertionError("sem tema " + tipo);
    }

    private String corpo(String texto, int tempo) {
        return "{\"texto\":" + mapper.writeValueAsString(texto) + ",\"tempoSegundos\":" + tempo + "}";
    }

    /** Nota = máximo de cada critério, ou {@code fixa} (>= 0) para todos. */
    private String notasJson(JsonNode criterios, int fixa) {
        List<String> itens = new ArrayList<>();
        for (JsonNode c : criterios) {
            int nota = fixa >= 0 ? fixa : c.get("pontosMax").asInt();
            itens.add("{\"criterioId\":" + c.get("id").asLong() + ",\"nota\":" + nota + "}");
        }
        return "{\"notas\":[" + String.join(",", itens) + "]}";
    }

    private JsonNode json(HttpResponse<String> r, int status) throws Exception {
        assertEquals(status, r.statusCode(), r.body());
        return mapper.readTree(r.body());
    }

    private Aluno novoAluno() throws Exception {
        String email = "disc-" + System.nanoTime() + "@qb.test";
        Usuario u = new Usuario();
        u.setNome("Aluno Discursiva");
        u.setEmail(email);
        u.setSenhaHash(SenhaHash.gerar("Test123456"));
        u.setEmailVerificado(true);
        usuarios.save(u);
        HttpRequest login = HttpRequest.newBuilder(URI.create("http://localhost:" + porta + "/api/login"))
                .header("Content-Type", "application/json")
                // IP distinto por login: o limite de login é por origem e os testes criam muitos alunos
                .header("X-Forwarded-For", "10.9." + (ips++ / 250) + "." + (ips % 250))
                .POST(HttpRequest.BodyPublishers.ofString(
                        "{\"email\":\"" + email + "\",\"senha\":\"Test123456\"}", StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> resposta = http.send(login, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(200, resposta.statusCode());
        return new Aluno(u, mapper.readTree(resposta.body()).get("token").asString());
    }

    private void assinar(Aluno aluno, String plano, String... escolhidos) {
        Plano p = planos.findByCodigo(plano).orElseThrow();
        Assinatura assinatura = new Assinatura();
        assinatura.setUsuarioId(aluno.usuario().getId());
        assinatura.setPlanoId(p.getId());
        assinatura.setGateway("manual");
        assinatura.setStatus(StatusAssinatura.ATIVA);
        assinatura.setPeriodoInicio(Instant.now().minusSeconds(60));
        assinatura.setPeriodoFim(Instant.now().plusSeconds(20 * 24L * 3600));
        assinaturas.save(assinatura);
        for (String concurso : escolhidos) {
            certames.save(new AssinaturaCertame(assinatura.getId(), concurso));
        }
    }

    private HttpResponse<String> chamar(Aluno aluno, String metodo, String caminho, String corpo) throws Exception {
        HttpRequest.BodyPublisher publisher = corpo == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(corpo, StandardCharsets.UTF_8);
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + porta + caminho))
                .header("Content-Type", "application/json")
                .method(metodo, publisher);
        if (aluno != null) {
            b.header("Authorization", "Bearer " + aluno.token());
        }
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }
}
