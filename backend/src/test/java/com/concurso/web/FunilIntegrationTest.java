package com.concurso.web;

import com.concurso.domain.EventoFunil;
import com.concurso.domain.Usuario;
import com.concurso.repo.EventoFunilRepository;
import com.concurso.repo.UsuarioRepository;
import com.concurso.service.SenhaHash;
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
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Funil de conversão: eventos anônimos do navegador e o resumo do admin. */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:funil;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
                "spring.jpa.hibernate.ddl-auto=create-drop",
                "concurso.seed.arquivo=questoes.json",
                "concurso.seed.extra-arquivo=",
                "concurso.seed.certames-arquivo=",
                "concurso.materiais.arquivo="
        })
class FunilIntegrationTest {

    @LocalServerPort
    private int porta;

    @Autowired
    private ObjectMapper mapper;

    @Autowired
    private UsuarioRepository usuarios;

    @Autowired
    private EventoFunilRepository eventos;

    private final HttpClient http = HttpClient.newHttpClient();

    @BeforeEach
    void limpar() {
        eventos.deleteAll();
    }

    private HttpResponse<String> chamar(String metodo, String caminho, String corpo, String token, String ip)
            throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + porta + caminho))
                .header("Content-Type", "application/json")
                .header("X-Forwarded-For", ip)
                .method(metodo, corpo == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(corpo, StandardCharsets.UTF_8));
        if (token != null) {
            b.header("Authorization", "Bearer " + token);
        }
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private String login(boolean admin) throws Exception {
        String email = "funil-" + System.nanoTime() + "@qb.test";
        Usuario u = new Usuario();
        u.setNome("Aluno Teste");
        u.setEmail(email);
        u.setSenhaHash(SenhaHash.gerar("Test123456"));
        u.setEmailVerificado(true);
        u.setAdmin(admin);
        usuarios.save(u);
        HttpResponse<String> r = chamar("POST", "/api/login",
                "{\"email\":\"" + email + "\",\"senha\":\"Test123456\"}", null, "10.9.0.1");
        assertEquals(200, r.statusCode(), r.body());
        return mapper.readTree(r.body()).get("token").asString();
    }

    private int evento(String tipo, String visitante, String origem, String ip) throws Exception {
        String corpo = "{\"tipo\":\"" + tipo + "\",\"visitante\":\"" + visitante + "\""
                + (origem == null ? "" : ",\"origem\":\"" + origem + "\"") + "}";
        return chamar("POST", "/api/publico/evento", corpo, null, ip).statusCode();
    }

    @Test
    void eventoPublicoContaVisitantesDistintosEDescartaLixo() throws Exception {
        assertEquals(204, evento("visita", "visitante-aaaa-1", "google.com", "10.9.1.1"));
        assertEquals(204, evento("visita", "visitante-aaaa-1", "google.com", "10.9.1.1")); // mesmo visitante
        assertEquals(204, evento("visita", "visitante-bbbb-2", null, "10.9.1.1"));
        assertEquals(204, evento("pratica_iniciada", "visitante-aaaa-1", null, "10.9.1.1"));
        // descartados em silêncio: tipo fora da lista, visitante inválido, origem com lixo vira nula
        assertEquals(204, evento("apagar_tudo", "visitante-aaaa-1", null, "10.9.1.1"));
        assertEquals(204, evento("visita", "x';drop", null, "10.9.1.1"));
        assertEquals(204, evento("planos_visto", "visitante-cccc-3", "<script>", "10.9.1.1"));
        assertEquals(204, chamar("POST", "/api/publico/evento", null, null, "10.9.1.1").statusCode());

        assertEquals(5, eventos.count());
        assertTrue(eventos.findAll().stream().filter(e -> e.getTipo().equals("planos_visto"))
                .allMatch(e -> e.getOrigem() == null));

        HttpResponse<String> r = chamar("GET", "/api/admin/funil?dias=7", null, login(true), "10.9.1.2");
        assertEquals(200, r.statusCode(), r.body());
        JsonNode j = mapper.readTree(r.body());
        Map<String, Long> etapas = new HashMap<>();
        j.get("etapas").forEach(e -> etapas.put(e.get("chave").asString(), e.get("total").asLong()));
        assertEquals(2L, etapas.get("visita"));
        assertEquals(1L, etapas.get("pratica_iniciada"));
        assertEquals(1L, etapas.get("planos_visto"));
        assertEquals(0L, etapas.get("pagamento"));
        assertTrue(etapas.get("cadastro") >= 1);
        assertEquals(8, j.get("etapas").size());
        assertEquals(7, j.get("dias").asInt());
        assertTrue(r.body().contains("\"google.com\"") && r.body().contains("\"direto\""));
    }

    @Test
    void separaCadaEtapaPorOrigemContandoVisitantesDistintos() throws Exception {
        String ip = "10.9.4.1";
        for (String v : new String[]{"visitante-c1-aaa", "visitante-c1-bbb", "visitante-c1-ccc"}) {
            evento("visita", v, "meta-c1", ip);
        }
        evento("pratica_iniciada", "visitante-c1-aaa", "meta-c1", ip);
        evento("pratica_iniciada", "visitante-c1-aaa", "meta-c1", ip); // repetiu: continua 1
        evento("pratica_iniciada", "visitante-c1-bbb", "meta-c1", ip);
        evento("pratica_concluida", "visitante-c1-aaa", "meta-c1", ip);
        evento("cadastro_aberto", "visitante-c1-aaa", "meta-c1", ip);
        evento("visita", "visitante-c3-ddd", "meta-c3", ip);
        evento("planos_visto", "visitante-c3-ddd", "meta-c3", ip);
        evento("checkout_iniciado", "visitante-c3-ddd", "meta-c3", ip);
        evento("planos_visto", "visitante-direto-1", null, ip); // aluno logado: etapa sem visita

        HttpResponse<String> r = chamar("GET", "/api/admin/funil?dias=7", null, login(true), "10.9.4.2");
        assertEquals(200, r.statusCode(), r.body());
        JsonNode origens = mapper.readTree(r.body()).get("origens");
        assertEquals(3, origens.size());
        conferirOrigem(origens.get(0), "meta-c1", 3, 2, 1, 0, 1, 0);
        conferirOrigem(origens.get(1), "meta-c3", 1, 0, 0, 1, 0, 1);
        conferirOrigem(origens.get(2), "direto", 0, 0, 0, 1, 0, 0);
        // só números agregados: o id do visitante nunca sai do banco
        assertFalse(r.body().contains("visitante-"), r.body());
    }

    private void conferirOrigem(JsonNode o, String nome, long visita, long iniciada, long concluida, long planos,
                                long cadastro, long checkout) {
        assertEquals(nome, o.get("origem").asString());
        JsonNode e = o.get("etapas");
        assertEquals(6, e.size());
        assertEquals(visita, e.get("visita").asLong());
        assertEquals(iniciada, e.get("pratica_iniciada").asLong());
        assertEquals(concluida, e.get("pratica_concluida").asLong());
        assertEquals(planos, e.get("planos_visto").asLong());
        assertEquals(cadastro, e.get("cadastro_aberto").asLong());
        assertEquals(checkout, e.get("checkout_iniciado").asLong());
    }

    @Test
    void listaMaisDeDezOrigens() throws Exception {
        for (int i = 0; i < 55; i++) {
            eventos.save(new EventoFunil("visita", "visitante-origem-" + i, "anuncio-" + i));
        }
        HttpResponse<String> r = chamar("GET", "/api/admin/funil?dias=7", null, login(true), "10.9.5.1");
        assertEquals(50, mapper.readTree(r.body()).get("origens").size());
    }

    @Test
    void resumoEhSoDoAdmin() throws Exception {
        assertEquals(401, chamar("GET", "/api/admin/funil", null, null, "10.9.2.1").statusCode());
        assertEquals(403, chamar("GET", "/api/admin/funil", null, login(false), "10.9.2.2").statusCode());
    }

    @Test
    void limitaPorIp() throws Exception {
        int ultimo = 0;
        for (int i = 0; i < 31; i++) {
            ultimo = evento("visita", "visitante-limite-" + i, null, "10.9.3.1");
        }
        assertEquals(429, ultimo);
    }
}
