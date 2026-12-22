package com.concurso.web;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Paginas publicas de SEO: HTML server-side, canonical, JSON-LD, robots e sitemap.
 * O conteudo pago (gabarito/explicacao) nao pode aparecer nessas paginas.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:seo;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
                "spring.jpa.hibernate.ddl-auto=create-drop",
                "concurso.seed.arquivo=questoes.json",
                "concurso.seed.extra-arquivo=",
                "concurso.seed.certames-arquivo=",
                "concurso.materiais.arquivo=classpath:materiais-teste.json",
                "concurso.materiais.unificados=classpath:materiais-unificados-teste.json",
                "concurso.seo.url=https://qbconcurso.com.br"
        })
class SeoIntegrationTest {

    @LocalServerPort
    private int porta;

    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void materialEntregaHtmlIndexavelComCanonicalEJsonLd() throws Exception {
        HttpResponse<String> resposta = get("/materiais/lei-5194-1966");

        assertEquals(200, resposta.statusCode());
        assertTrue(resposta.headers().firstValue("content-type").orElse("").contains("text/html"));
        String html = resposta.body();
        assertTrue(html.contains("<h1>Lei nº 5.194/1966</h1>"), "h1 com o titulo");
        assertTrue(html.contains("Art. 1º"), "conteudo integral");
        assertTrue(html.contains("rel=\"canonical\" href=\"https://qbconcurso.com.br/materiais/lei-5194-1966\""),
                "canonical absoluto");
        assertTrue(html.contains("application/ld+json"), "dados estruturados");
        assertTrue(html.contains("\"@type\":\"Article\""), "schema Article");
        assertTrue(html.contains("<meta name=\"robots\" content=\"index,follow"), "indexavel");
    }

    @Test
    void materialReunidoRedirecionaParaAPaginaDaDisciplina() throws Exception {
        HttpResponse<String> antigo = get("/materiais/regimento-interno-crea-am");
        assertEquals(301, antigo.statusCode());
        assertEquals("https://qbconcurso.com.br/materiais/engenharia-para-concursos",
                antigo.headers().firstValue("location").orElse(""));

        HttpResponse<String> pagina = get("/materiais/engenharia-para-concursos");
        assertEquals(200, pagina.statusCode());
        assertTrue(pagina.body().contains("<h2>Registro</h2>"));
        assertTrue(pagina.body().contains("<strong>Conselho.</strong>"));
        assertTrue(pagina.body().contains("&lt;regional&gt;"), "texto escapado");
        assertTrue(pagina.body().contains("CREA-AM"), "certames em que a disciplina cai");

        for (String lista : new String[]{"/materiais", "/sitemap.xml", "/materiais/lei-5194-1966"}) {
            assertFalse(get(lista).body().contains("/materiais/regimento-interno-crea-am"), lista);
        }
        assertTrue(get("/materiais").body().contains("/materiais/engenharia-para-concursos"));
        assertTrue(get("/sitemap.xml").body().contains("/materiais/engenharia-para-concursos"));
    }

    @Test
    void materialInexistenteResponde404ComNoindex() throws Exception {
        HttpResponse<String> resposta = get("/materiais/nao-existe");

        assertEquals(404, resposta.statusCode());
        assertTrue(resposta.body().contains("noindex"), "404 nao deve ser indexado");
    }

    @Test
    void robotsApontaParaSitemapEBloqueiaApi() throws Exception {
        HttpResponse<String> resposta = get("/robots.txt");

        assertEquals(200, resposta.statusCode());
        String corpo = resposta.body();
        assertTrue(corpo.contains("Disallow: /api/"));
        assertTrue(corpo.contains("Sitemap: https://qbconcurso.com.br/sitemap.xml"));
    }

    @Test
    void sitemapListaMateriaisEMaterias() throws Exception {
        HttpResponse<String> resposta = get("/sitemap.xml");

        assertEquals(200, resposta.statusCode());
        String xml = resposta.body();
        assertTrue(xml.contains("<urlset"));
        assertTrue(xml.contains("https://qbconcurso.com.br/materiais/lei-5194-1966"));
        assertTrue(xml.contains("https://qbconcurso.com.br/materias/lingua-portuguesa"));
        assertTrue(xml.contains("<lastmod>"), "material deve trazer lastmod");
    }

    @Test
    void paginaDeMateriaNaoExpoeGabaritoNemExplicacao() throws Exception {
        HttpResponse<String> resposta = get("/materias/lingua-portuguesa");

        assertEquals(200, resposta.statusCode());
        String html = resposta.body();
        assertTrue(html.contains("<h1>Língua Portuguesa</h1>"));
        assertTrue(html.contains("alternativas"), "amostra de alternativas");
        assertTrue(html.contains("O que mais cai em Língua Portuguesa"), "assuntos mais cobrados");
        assertTrue(html.contains("Assuntos e quantidade de questões"), "lista de assuntos");

        String explicacao = explicacaoDeLinguaPortuguesa();
        assertFalse(html.contains(explicacao.substring(0, 40)),
                "a explicacao (conteudo pago) nao pode vazar na pagina publica");
    }

    @Test
    void planosEFaqTemConteudoEJsonLd() throws Exception {
        HttpResponse<String> planos = get("/planos");
        assertEquals(200, planos.statusCode());
        assertTrue(planos.body().contains("Plus"), "planos atuais (Básico e Plus)");
        assertTrue(planos.body().contains("R$"));

        HttpResponse<String> faq = get("/faq");
        assertEquals(200, faq.statusCode());
        assertTrue(faq.body().contains("\"@type\":\"FAQPage\""));
        assertTrue(faq.body().contains("Perguntas frequentes"));
    }

    @Test
    void editaisTemPaginasIndexaveisENoSitemap() throws Exception {
        HttpResponse<String> hub = get("/editais");
        assertEquals(200, hub.statusCode());
        assertTrue(hub.body().contains("Editais verticalizados"));
        assertTrue(hub.body().contains("href=\"/editais/pc-am\""));

        HttpResponse<String> edital = get("/editais/pc-am");
        assertEquals(200, edital.statusCode());
        assertTrue(edital.body().contains("Edital verticalizado — Polícia Civil do Amazonas"));
        assertTrue(edital.body().contains("rel=\"canonical\" href=\"https://qbconcurso.com.br/editais/pc-am\""));

        assertEquals(404, get("/editais/nao-existe").statusCode());
        assertEquals(404, get("/editais/%3Cscript%3E").statusCode());
        assertTrue(get("/sitemap.xml").body().contains("https://qbconcurso.com.br/editais/pf"));
    }

    @Test
    void slugAntigoDeMateriaRedirecionaParaAAtual() throws Exception {
        HttpClient semSeguir = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER).build();
        HttpResponse<String> antiga = semSeguir.send(HttpRequest.newBuilder(
                URI.create("http://localhost:" + porta + "/materias/nocoes-de-lingua-portuguesa")).GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(301, antiga.statusCode());
        assertEquals("https://qbconcurso.com.br/materias/lingua-portuguesa",
                antiga.headers().firstValue("location").orElse(""));
        // nome unificado que não lembra o antigo: vem do mapa, não da semelhança
        HttpResponse<String> unificada = semSeguir.send(HttpRequest.newBuilder(
                URI.create("http://localhost:" + porta + "/materias/etica-no-servico-publico")).GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(301, unificada.statusCode());
        assertEquals("https://qbconcurso.com.br/materias/direito-administrativo",
                unificada.headers().firstValue("location").orElse(""));
        assertEquals(404, get("/materias/astrofisica-quantica").statusCode());
    }

    @Test
    void hubDeMateriaisListaOsSlugs() throws Exception {
        HttpResponse<String> resposta = get("/materiais");

        assertEquals(200, resposta.statusCode());
        assertTrue(resposta.body().contains("href=\"/materiais/lei-5194-1966\""));
        assertTrue(resposta.body().contains("<h2>Por disciplina</h2>"));
    }

    @Test
    void paginasInstitucionaisExistemEEstaoNoRodapeENoSitemap() throws Exception {
        String sobre = get("/sobre").body();
        assertTrue(sobre.contains("<h1>Sobre o QB Concurso</h1>"));
        assertTrue(sobre.contains("inteligência artificial"), "declara o uso de IA na redação");
        assertTrue(sobre.contains("CNPJ"), "identifica a empresa responsável");
        assertTrue(get("/contato").body().contains("mailto:"));
        String rodape = get("/materiais/lei-5194-1966").body();
        String sitemap = get("/sitemap.xml").body();
        for (String caminho : new String[]{"/sobre", "/contato", "/termos.html", "/privacidade.html"}) {
            assertTrue(rodape.contains("href=\"" + caminho + "\""), caminho);
            assertTrue(sitemap.contains("https://qbconcurso.com.br" + caminho + "<"), caminho);
        }
    }

    @Test
    void sobreNomeOsResponsaveisEContatoUsaODominioDoSite() throws Exception {
        String sobre = get("/sobre").body();
        assertTrue(sobre.contains("Marineide Ferreira Brito"));
        assertTrue(sobre.contains("mestre em educação"));
        assertTrue(sobre.contains("Renê Vieira Peres Neto"));
        assertFalse(sobre.contains("OAB"), "a OAB so' aparece se configurada");
        String contato = get("/contato").body();
        assertTrue(contato.contains("mailto:contato@qbconcurso.com.br"));
        assertFalse(contato.contains("qbconcurso.online"));
    }

    @Test
    void materiaEEditalTemTextoEditorialSemGabarito() throws Exception {
        String materia = get("/materias/lingua-portuguesa").body();
        assertTrue(materia.contains("Como a banca costuma cobrar"));
        assertTrue(materia.contains("Como estudar"));
        assertTrue(materia.contains("<!--anuncio") == false);
        String edital = get("/editais/pc-am").body();
        assertTrue(edital.contains("Sobre este concurso"));
        assertTrue(edital.contains("Como a banca FGV costuma cobrar"));
        assertFalse(edital.contains("Gabarito"));
        assertFalse(get("/editais").body().isBlank());
    }

    @Test
    void planosPagosTemDescricoesDiferentes() throws Exception {
        String planos = get("/planos").body();
        assertTrue(planos.contains("tutor de IA"));
        assertTrue(planos.contains("Não inclui o tutor de IA"));
    }

    @Test
    void linksInternosDasPaginasPublicasNaoQuebram() throws Exception {
        java.util.Set<String> paginas = new java.util.TreeSet<>();
        java.util.regex.Matcher loc = java.util.regex.Pattern
                .compile("<loc>https://qbconcurso.com.br([^<]*)</loc>").matcher(get("/sitemap.xml").body());
        while (loc.find()) {
            paginas.add(loc.group(1).isEmpty() ? "/" : loc.group(1));
        }
        java.util.Set<String> alvos = new java.util.TreeSet<>();
        for (String pagina : paginas) {
            if (pagina.endsWith(".html") || pagina.equals("/")) {
                continue;
            }
            java.util.regex.Matcher href = java.util.regex.Pattern.compile("href=\"(/[^\"#?]*)\"")
                    .matcher(get(pagina).body());
            while (href.find()) {
                alvos.add(href.group(1));
            }
        }
        for (String alvo : alvos) {
            if (alvo.equals("/") || alvo.endsWith(".html") || alvo.endsWith(".png") || alvo.endsWith(".svg")) {
                continue;
            }
            int status = get(alvo).statusCode();
            assertTrue(status == 200 || status == 301, alvo + " respondeu " + status);
        }
    }

    /** O Google descarta o bloco inteiro quando o JSON-LD nao e' valido (aconteceu nas paginas de material). */
    @Test
    void paginasDoSitemapRespondem200ComJsonLdValido() throws Exception {
        java.util.regex.Matcher loc = java.util.regex.Pattern
                .compile("<loc>https://qbconcurso.com.br([^<]*)</loc>").matcher(get("/sitemap.xml").body());
        java.util.regex.Pattern bloco = java.util.regex.Pattern
                .compile("<script type=\"application/ld\\+json\">(.*?)</script>", java.util.regex.Pattern.DOTALL);
        ObjectMapper estrito = tools.jackson.databind.json.JsonMapper.builder()
                .enable(tools.jackson.databind.DeserializationFeature.FAIL_ON_TRAILING_TOKENS).build();
        int conferidos = 0;
        while (loc.find()) {
            String pagina = loc.group(1);
            // a home e os .html vem do build do frontend, que nao existe no teste do backend
            if (pagina.equals("/") || pagina.endsWith(".html")) {
                continue;
            }
            HttpResponse<String> resposta = get(pagina);
            assertEquals(200, resposta.statusCode(), pagina);
            assertFalse(resposta.body().contains("noindex"), pagina);
            java.util.regex.Matcher m = bloco.matcher(resposta.body());
            assertTrue(m.find(), "sem JSON-LD: " + pagina);
            do {
                String json = m.group(1);
                org.junit.jupiter.api.Assertions.assertDoesNotThrow(() -> estrito.readTree(json), pagina);
                conferidos++;
            } while (m.find());
        }
        assertTrue(conferidos > 10, "paginas conferidas: " + conferidos);
    }

    @Test
    void barraNoFimLevaAoEnderecoCanonico() throws Exception {
        for (String caminho : new String[]{"/materiais", "/materias", "/editais", "/editais/pc-am", "/faq", "/sobre"}) {
            HttpResponse<String> resposta = get(caminho + "/");
            assertEquals(301, resposta.statusCode(), caminho);
            assertEquals(caminho, resposta.headers().firstValue("location").orElse(""), caminho);
            assertEquals(200, get(caminho).statusCode(), caminho);
        }
        assertEquals(404, get("//exemplo.com/").statusCode(), "nao pode virar redirecionamento para fora");
    }

    @Test
    void semConfiguracaoNaoHaNadaDeAnuncio() throws Exception {
        HttpResponse<String> edital = get("/editais/pc-am");
        for (String proibido : new String[]{"adsbygoogle", "consentimento", "google-adsense-account", "<!--anuncio"}) {
            assertFalse(edital.body().contains(proibido), proibido);
        }
        assertTrue(edital.headers().firstValue("content-security-policy").isEmpty(), "vale a CSP do Caddy");

        HttpResponse<String> ads = get("/ads.txt");
        assertEquals(200, ads.statusCode());
        assertTrue(ads.body().lines().allMatch(l -> l.startsWith("#")), "ads.txt so' com comentario");
    }

    @Test
    void enderecoInexistenteMostraPaginaDoSite() throws Exception {
        HttpResponse<String> resposta = get("/nao-existe-xyz");
        assertEquals(404, resposta.statusCode());
        assertTrue(resposta.body().contains("Página não encontrada"));
        assertTrue(resposta.body().contains("noindex"));
        assertFalse(resposta.body().contains("Whitelabel"));

        // a API continua em JSON
        HttpResponse<String> api = get("/api/publico/nao-existe");
        assertEquals(404, api.statusCode());
        assertFalse(api.body().contains("<main>"));
    }

    private String explicacaoDeLinguaPortuguesa() throws Exception {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("questoes.json")) {
            JsonNode raiz = mapper.readTree(in);
            for (JsonNode q : raiz) {
                if ("Língua Portuguesa".equals(q.get("materia").asString())) {
                    return q.get("explicacao").asString();
                }
            }
        }
        throw new IllegalStateException("seed sem questão de Língua Portuguesa");
    }

    private HttpResponse<String> get(String caminho) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + porta + caminho))
                .header("Accept", "text/html,application/xhtml+xml,*/*;q=0.8") // como um navegador
                .GET()
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }
}
