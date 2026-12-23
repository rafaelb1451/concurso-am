package com.concurso.seo;

import com.concurso.domain.MaterialEstudo;
import com.concurso.domain.Plano;
import com.concurso.service.planejamento.EditalService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import static com.concurso.seo.HtmlPaginas.data;
import static com.concurso.seo.HtmlPaginas.h;
import static com.concurso.seo.HtmlPaginas.texto;
import static com.concurso.seo.HtmlPaginas.truncar;

/**
 * Paginas publicas indexaveis (HTML server-side) + robots.txt e sitemap.xml.
 *
 * <p>Aditivo ao SPA: a aplicacao continua em {@code /}; estas rotas existem para o Google
 * rastrear conteudo real sem depender de renderizacao JavaScript.</p>
 */
@Controller
public class SeoController {

    private static final MediaType HTML = new MediaType("text", "html", StandardCharsets.UTF_8);
    private static final MediaType TEXTO = new MediaType("text", "plain", StandardCharsets.UTF_8);
    private static final MediaType XML = new MediaType("application", "xml", StandardCharsets.UTF_8);
    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("yyyy-MM-dd")
            .withZone(ZoneId.of("America/Sao_Paulo"));

    private final SeoService seo;
    private final com.concurso.service.planejamento.EditalService editais;
    private final ObjectMapper mapper;
    private final Anuncios anuncios;
    private final MateriaisUnificados unificados;
    private final SeoTextos textos;
    private final String baseUrl;

    public SeoController(SeoService seo, com.concurso.service.planejamento.EditalService editais, ObjectMapper mapper,
                         Anuncios anuncios, MateriaisUnificados unificados, SeoTextos textos,
                         @Value("${concurso.seo.url:https://qbconcurso.com.br}") String baseUrl) {
        this.seo = seo;
        this.editais = editais;
        this.mapper = mapper;
        this.anuncios = anuncios;
        this.unificados = unificados;
        this.textos = textos;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    // ------------------------------------------------------------------ materiais

    @GetMapping(value = "/materiais", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> materiais() {
        List<MaterialEstudo> lista = proprios();
        List<MateriaisUnificados.Pagina> disciplinas = unificados.todas();
        int total = lista.size() + disciplinas.size();
        StringBuilder corpo = new StringBuilder();
        corpo.append(migalha(List.of(new String[]{"Início", "/"}, new String[]{"Materiais", "/materiais"})));
        corpo.append("<h1>Materiais de estudo</h1>");
        corpo.append("<p class=\"sub\">Leis, normas e guias de estudo dos concursos da Região Norte e ")
                .append("federais (PF e PRF). Primeiro, as disciplinas que caem em quase todos; ")
                .append("depois, o que é próprio de cada certame. ")
                .append(total).append(" materiais publicados.</p>");
        corpo.append("<p>Os materiais do QB Concurso são resumos de apoio escritos para quem estuda por edital: "
                + "cada página junta o que mais cai de uma disciplina, aponta a norma de referência e mostra onde "
                + "o assunto aparece nos concursos atendidos. Eles não substituem a lei nem o edital, que "
                + "prevalecem em caso de diferença. Depois de ler, treine nas <a href=\"/materias\">questões por "
                + "matéria</a> e confira a ordem de estudo nos <a href=\"/editais\">editais verticalizados</a>. "
                + "Sobre quem escreve e revisa, veja a página <a href=\"/sobre\">Sobre</a>.</p>");
        if (!disciplinas.isEmpty()) {
            corpo.append("<h2>Por disciplina</h2><ul class=\"lista\">");
            for (MateriaisUnificados.Pagina p : disciplinas) {
                corpo.append("<li><a href=\"/materiais/").append(h(p.slug())).append("\">")
                        .append(h(p.titulo())).append("</a><span>")
                        .append(h(truncar(p.resumo(), 160))).append("</span></li>");
            }
            corpo.append("</ul>");
        }

        String concurso = null;
        boolean aberto = false;
        for (MaterialEstudo m : lista) {
            if (!Objects.equals(concurso, m.getConcurso())) {
                if (aberto) {
                    corpo.append("</ul>");
                }
                concurso = m.getConcurso();
                corpo.append("<h2>").append(h(concurso)).append("</h2><ul class=\"lista\">");
                aberto = true;
            }
            corpo.append("<li><a href=\"/materiais/").append(h(m.getSlug())).append("\">")
                    .append(h(m.getTitulo())).append("</a>");
            if (m.getResumo() != null && !m.getResumo().isBlank()) {
                corpo.append("<span>").append(h(truncar(m.getResumo(), 140))).append("</span>");
            }
            corpo.append("</li>");
        }
        if (aberto) {
            corpo.append("</ul>");
        }
        corpo.append(caixaCta("Quer praticar com questões comentadas?",
                "Crie uma conta gratuita e responda 10 questões por dia."));

        String jsonLd = json(mapa(
                "@context", "https://schema.org",
                "@type", "CollectionPage",
                "name", "Materiais de estudo — QB Concurso",
                "url", baseUrl + "/materiais",
                "isPartOf", mapa("@type", "WebSite", "name", "QB Concurso", "url", baseUrl + "/")));

        return html("Materiais de estudo — leis comentadas | QB Concurso",
                "Leis, normas e guias de estudo por concurso (PM, PC, PF, PRF, tribunais, fiscal e saúde): "
                        + total + " materiais de estudo.",
                "/materiais", jsonLd, corpo.toString());
    }

    /** Materiais que mudaram de endereco e seguem no indice do Google. */
    private static final Map<String, String> RENOMEADOS = Map.of(
            "lingua-portuguesa-pdf", "lingua-portuguesa",
            "regimento-interno-crea-am", "regimento-crea-am");

    @GetMapping(value = "/materiais/{slug}", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> material(@PathVariable String slug, HttpServletRequest req) {
        Optional<MateriaisUnificados.Pagina> disciplina = unificados.pagina(slug);
        if (disciplina.isPresent()) {
            return unificado(disciplina.get(), req);
        }
        // o resumo de cada certame saiu do site publico: o endereco antigo leva 'a pagina da disciplina
        Optional<MateriaisUnificados.Pagina> substituta = unificados.substituta(slug);
        if (substituta.isPresent()) {
            return redirecionar("/materiais/" + substituta.get().slug());
        }
        Optional<MaterialEstudo> encontrado = seo.material(slug);
        if (encontrado.isEmpty() && RENOMEADOS.containsKey(slug)) {
            return redirecionar("/materiais/" + RENOMEADOS.get(slug));
        }
        if (encontrado.isEmpty()) {
            return naoEncontrada();
        }
        MaterialEstudo m = encontrado.get();
        String caminho = "/materiais/" + m.getSlug();
        // a mesma disciplina tem um material por certame: sem o certame, titulo e descricao se repetem
        String certame = m.getConcurso() == null || m.getConcurso().isBlank() ? "" : m.getConcurso();
        String titulo = m.getTitulo() + (certame.isEmpty() ? "" : " — " + certame) + " | QB Concurso";
        String resumo = m.getResumo() != null && !m.getResumo().isBlank() ? m.getResumo() : m.getConteudo();
        String descricao = certame.isEmpty() ? truncar(resumo, 155)
                : truncar(resumo, 120) + " Estudo para " + certame + ".";

        StringBuilder corpo = new StringBuilder();
        corpo.append(migalha(List.of(
                new String[]{"Início", "/"},
                new String[]{"Materiais", "/materiais"},
                new String[]{m.getTitulo(), caminho})));
        corpo.append("<h1>").append(h(m.getTitulo())).append("</h1>");
        corpo.append("<p class=\"meta\">");
        if (m.getCategoria() != null) {
            corpo.append(h(m.getCategoria().name())).append(" · ");
        }
        if (m.getFonte() != null && !m.getFonte().isBlank()) {
            corpo.append(h(m.getFonte())).append(" · ");
        }
        if (m.getConcurso() != null) {
            corpo.append(h(m.getConcurso())).append(" · ");
        }
        corpo.append("atualizado em ").append(data(m.getAtualizadoEm())).append("</p>");
        corpo.append("<div class=\"conteudo\">").append(texto(m.getConteudo())).append("</div>");
        corpo.append(Anuncios.Formato.ARTIGO.marca()).append(Anuncios.Formato.LATERAL.marca());
        corpo.append(relacionados(m));
        corpo.append(caixaCta("Estude com questões comentadas",
                "Este material faz parte do banco de questões do QB Concurso. "
                        + "Crie sua conta gratuita para praticar."));
        corpo.append("<p><a href=\"/materiais\">← Todos os materiais</a></p>");

        String jsonLd = artigo(m.getTitulo(), descricao, caminho, m.getAtualizadoEm().toString(),
                m.getConcurso() == null ? "concursos públicos" : m.getConcurso());

        return comAnuncios(req, titulo, descricao, caminho, jsonLd, corpo.toString());
    }

    /** Pagina unica da disciplina, no lugar dos resumos repetidos de cada certame. */
    private ResponseEntity<String> unificado(MateriaisUnificados.Pagina p, HttpServletRequest req) {
        String caminho = "/materiais/" + p.slug();
        StringBuilder corpo = new StringBuilder();
        corpo.append(migalha(List.of(
                new String[]{"Início", "/"},
                new String[]{"Materiais", "/materiais"},
                new String[]{p.titulo(), caminho})));
        corpo.append("<h1>").append(h(p.titulo())).append("</h1>");
        corpo.append("<p class=\"meta\">Resumo do QB Concurso (não é norma) · atualizado em ")
                .append(p.atualizadoEm().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))).append("</p>");
        corpo.append("<p class=\"sub\">").append(h(p.resumo())).append("</p>");
        corpo.append("<div class=\"conteudo\">");
        for (MateriaisUnificados.Secao secao : p.secoes()) {
            corpo.append("<h2>").append(h(secao.titulo())).append("</h2>")
                    .append(texto(String.join("\n\n", secao.paragrafos())));
        }
        corpo.append("</div>");
        corpo.append(Anuncios.Formato.ARTIGO.marca()).append(Anuncios.Formato.LATERAL.marca());

        LinkedHashMap<String, Boolean> certames = new LinkedHashMap<>();
        seo.materiais().stream().filter(m -> p.reune().contains(m.getSlug()))
                .map(MaterialEstudo::getConcurso).filter(Objects::nonNull)
                .forEach(c -> certames.put(c, true));
        if (!certames.isEmpty()) {
            corpo.append("<h2>Onde esta disciplina cai</h2><p>")
                    .append(h(String.join(", ", certames.keySet())))
                    .append(". O peso e os tópicos mudam de um edital para outro: confira o seu em ")
                    .append("<a href=\"/editais\">editais</a>.</p>");
        }
        seo.materia(p.materia()).ifPresent(m -> corpo.append("<h2>Questões da matéria</h2><p><a href=\"/materias/")
                .append(h(m.slug())).append("\">").append(h(m.nome())).append("</a>: ")
                .append(m.questoes()).append(" questões no banco.</p>"));
        corpo.append(caixaCta("Estude com questões comentadas",
                "Crie sua conta gratuita para responder questões desta disciplina, com comentário e fundamento."));
        corpo.append("<p><a href=\"/materiais\">← Todos os materiais</a></p>");

        String descricao = truncar(p.resumo(), 155);
        return comAnuncios(req, p.titulo() + " | QB Concurso", descricao, caminho,
                artigo(p.titulo(), descricao, caminho, p.atualizadoEm().toString(), "concursos públicos"),
                corpo.toString());
    }

    /** Materiais que continuam com pagina propria no site (os que nenhuma pagina unificada reuniu). */
    private List<MaterialEstudo> proprios() {
        return seo.materiais().stream()
                .filter(m -> unificados.substituta(m.getSlug()).isEmpty() && unificados.pagina(m.getSlug()).isEmpty())
                .toList();
    }

    /** Artigo + trilha num so' array: dois objetos soltos no mesmo bloco nao sao JSON valido e o Google descarta. */
    private String artigo(String titulo, String descricao, String caminho, String data, String assunto) {
        return json(List.of(mapa(
                "@context", "https://schema.org",
                "@type", "Article",
                "headline", titulo,
                "description", descricao,
                "datePublished", data,
                "dateModified", data,
                "inLanguage", "pt-BR",
                "about", assunto,
                "keywords", assunto,
                "mainEntityOfPage", baseUrl + caminho,
                "author", mapa("@type", "Organization", "name", "QB Concurso", "url", baseUrl + "/sobre"),
                "publisher", mapa("@type", "Organization", "name", "QB Concurso", "url", baseUrl + "/")),
                mapa(
                "@context", "https://schema.org",
                "@type", "BreadcrumbList",
                "itemListElement", List.of(
                        mapa("@type", "ListItem", "position", 1, "name", "Início", "item", baseUrl + "/"),
                        mapa("@type", "ListItem", "position", 2, "name", "Materiais", "item", baseUrl + "/materiais"),
                        mapa("@type", "ListItem", "position", 3, "name", titulo, "item", baseUrl + caminho)))));
    }

    // ------------------------------------------------------------------ materias

    @GetMapping(value = "/materias", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> materias() {
        List<SeoService.Materia> lista = seo.materias();
        StringBuilder corpo = new StringBuilder();
        corpo.append(migalha(List.of(new String[]{"Início", "/"}, new String[]{"Matérias", "/materias"})));
        corpo.append("<h1>Matérias dos concursos</h1>");
        corpo.append("<p class=\"sub\">Matérias cobradas pelas bancas (FGV, Cebraspe, FCC, IDECAN e outras) ")
                .append("nos concursos atendidos, com o número de questões no banco.</p>");
        corpo.append("<p>Cada matéria tem uma página própria com a explicação do conteúdo, o que costuma cair, "
                + "uma sugestão de como estudar, os assuntos mais cobrados e os concursos que a incluem no edital. "
                + "As questões vêm de provas oficiais (com banca, ano e órgão) e de questões autorais, sempre "
                + "identificadas, e o gabarito comentado fica na área do aluno. Para uma visão por concurso, "
                + "consulte os <a href=\"/editais\">editais verticalizados</a>; para ler o resumo de uma disciplina, "
                + "os <a href=\"/materiais\">materiais de estudo</a>.</p><ul class=\"lista\">");
        for (SeoService.Materia m : lista) {
            corpo.append("<li><a href=\"/materias/").append(h(m.slug())).append("\">")
                    .append(h(m.nome())).append("</a><span>")
                    .append(m.questoes()).append(" questões no banco</span></li>");
        }
        corpo.append("</ul>");
        corpo.append(caixaCta("Pratique por matéria",
                "O plano gratuito libera 10 questões por dia, com comentário e fundamento."));

        String jsonLd = json(mapa(
                "@context", "https://schema.org",
                "@type", "CollectionPage",
                "name", "Matérias dos concursos — QB Concurso",
                "url", baseUrl + "/materias"));

        return html("Matérias dos concursos públicos — questões comentadas | QB Concurso",
                "Matérias cobradas nos concursos policiais, de tribunais, fiscais e da saúde, "
                        + "com contagem de questões comentadas.",
                "/materias", jsonLd, corpo.toString());
    }

    @GetMapping(value = "/materias/{slug}", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> materia(@PathVariable String slug, HttpServletRequest req) {
        Optional<SeoService.Materia> encontrada = seo.materia(slug);
        if (encontrada.isEmpty()) {
            // matéria unificada/reclassificada: o slug antigo continua no índice do Google e
            // virava 404 ("nocoes-de-direito-constitucional" -> "direito-constitucional")
            Optional<SeoService.Materia> parecida = seo.materiaParecida(slug);
            return parecida.isPresent() ? redirecionar("/materias/" + parecida.get().slug()) : naoEncontrada();
        }
        SeoService.Materia m = encontrada.get();
        String caminho = "/materias/" + m.slug();
        String titulo = m.nome() + " — questões comentadas | QB Concurso";
        String descricao = truncar("Questões de " + m.nome() + " de provas oficiais e autorais, "
                + "por banca e assunto. " + m.questoes()
                + " questões no banco, com comentário e fundamento.", 155);

        StringBuilder corpo = new StringBuilder();
        corpo.append(migalha(List.of(
                new String[]{"Início", "/"},
                new String[]{"Matérias", "/materias"},
                new String[]{m.nome(), caminho})));
        corpo.append("<h1>").append(h(m.nome())).append("</h1>");
        corpo.append("<p class=\"sub\">").append(m.questoes())
                .append(" questões no banco, de provas oficiais e autorais, com comentário.</p>");

        List<SeoService.Assunto> assuntos = seo.assuntos(m.nome());
        Optional<SeoTextos.Materia> texto = textos.materia(m.slug());
        List<EditalService.EditalDaMateria> cobrem = editais.editaisPorMateria().getOrDefault(m.nome(), List.of());
        if (texto.isPresent()) {
            corpo.append("<h2>O que é ").append(h(m.nome())).append(" nos concursos</h2><p>")
                    .append(h(texto.get().intro())).append("</p>");
            corpo.append("<h2>Como a banca costuma cobrar</h2><p>").append(h(texto.get().cai())).append("</p>");
            corpo.append("<h2>Como estudar</h2><p>").append(h(texto.get().estudar())).append("</p>");
        } else {
            corpo.append("<h2>Sobre esta matéria</h2><p>").append(h(m.nome())).append(" reúne ").append(m.questoes())
                    .append(" questões no banco do QB Concurso, distribuídas em ").append(assuntos.size())
                    .append(assuntos.size() == 1 ? " assunto" : " assuntos").append(". ");
            if (!cobrem.isEmpty()) {
                corpo.append("Ela consta no edital de ").append(cobrem.size())
                        .append(cobrem.size() == 1 ? " concurso" : " concursos")
                        .append(" atendidos pela plataforma, o que ajuda a entender o peso que as bancas dão ao tema. ");
            }
            corpo.append("Comece pelos assuntos com mais questões, que indicam o que a banca mais repete, e use o "
                    + "resultado das questões para decidir o que revisar. Confira sempre o conteúdo programático "
                    + "do seu edital, que define a profundidade exigida.</p>");
        }
        if (!cobrem.isEmpty()) {
            corpo.append("<h2>Concursos que cobram ").append(h(m.nome())).append("</h2><ul class=\"relacionados\">");
            for (EditalService.EditalDaMateria c : cobrem) {
                corpo.append("<li><a href=\"/editais/").append(h(c.certame().toLowerCase(Locale.ROOT))).append("\">")
                        .append(h(c.titulo())).append("</a></li>");
            }
            corpo.append("</ul>");
        }
        if (!assuntos.isEmpty()) {
            corpo.append("<h2>O que mais cai em ").append(h(m.nome())).append("</h2>");
            corpo.append("<p>O banco reúne questões de ").append(assuntos.size())
                    .append(assuntos.size() == 1 ? " assunto" : " assuntos")
                    .append(" desta matéria. Os mais cobrados são ");
            int destaque = Math.min(3, assuntos.size());
            for (int i = 0; i < destaque; i++) {
                corpo.append(i > 0 ? (i == destaque - 1 ? " e " : ", ") : "")
                        .append(h(assuntos.get(i).nome())).append(" (")
                        .append(assuntos.get(i).questoes()).append(")");
            }
            corpo.append(". Estudar primeiro o que a banca mais repete rende mais por hora de estudo; "
                    + "o cronograma da plataforma faz essa ordem por você.</p>");
            corpo.append("<h2>Assuntos e quantidade de questões</h2><ul class=\"lista\">");
            for (SeoService.Assunto a : assuntos.stream().limit(15).toList()) {
                corpo.append("<li>").append(h(a.nome())).append("<span>").append(a.questoes())
                        .append(a.questoes() == 1 ? " questão" : " questões").append("</span></li>");
            }
            corpo.append("</ul>");
        }

        List<SeoService.Amostra> amostras = seo.amostras(m.nome(), assuntos.size() < 6 ? 8 : 4);
        if (!amostras.isEmpty()) {
            corpo.append("<h2>Amostra de questões</h2>");
            for (SeoService.Amostra a : amostras) {
                corpo.append("<article class=\"questao\"><p>").append(h(a.enunciado())).append("</p>");
                if (!a.alternativas().isEmpty()) {
                    corpo.append("<ol class=\"alternativas\">");
                    for (int i = 0; i < a.alternativas().size(); i++) {
                        corpo.append("<li><strong>")
                                .append((char) ('A' + i)).append(")</strong> ")
                                .append(h(a.alternativas().get(i))).append("</li>");
                    }
                    corpo.append("</ol>");
                }
                corpo.append("</article>");
            }
        }
        List<MateriaisUnificados.Pagina> resumos = unificados.todas().stream()
                .filter(p -> p.materia().equals(m.slug())).toList();
        if (!resumos.isEmpty()) {
            corpo.append("<h2>Resumo para estudar</h2><ul class=\"relacionados\">");
            for (MateriaisUnificados.Pagina p : resumos) {
                corpo.append("<li><a href=\"/materiais/").append(h(p.slug())).append("\">")
                        .append(h(p.titulo())).append("</a></li>");
            }
            corpo.append("</ul>");
        }
        corpo.append(Anuncios.Formato.ARTIGO.marca()).append(Anuncios.Formato.LATERAL.marca());
        corpo.append(caixaCta("Veja o gabarito comentado",
                "Crie uma conta gratuita para responder, ver o comentário e o fundamento legal "
                        + "de cada questão."));
        corpo.append("<p><a href=\"/materias\">← Todas as matérias</a></p>");

        String jsonLd = json(mapa(
                "@context", "https://schema.org",
                "@type", "CollectionPage",
                "name", m.nome() + " — questões comentadas",
                "url", baseUrl + caminho,
                "about", mapa("@type", "Thing", "name", m.nome())));

        return comAnuncios(req, titulo, descricao, caminho, jsonLd, corpo.toString());
    }

    // ------------------------------------------------------------------ editais

    private static final Map<String, String> SITUACOES = Map.of(
            "ABERTO", "Inscrições abertas", "PREVISTO", "Edital previsto", "AUTORIZADO", "Concurso autorizado",
            "ENCERRADO", "Inscrições encerradas", "A_CONFIRMAR", "Datas a confirmar");

    @GetMapping(value = "/editais", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> editais() {
        var lista = editais.listar(new com.concurso.service.planejamento.EditalService.Filtro(null, null, null, null, null));
        StringBuilder corpo = new StringBuilder();
        corpo.append(migalha(List.of(new String[]{"Início", "/"}, new String[]{"Editais", "/editais"})));
        corpo.append("<h1>Editais verticalizados</h1>");
        corpo.append("<p class=\"sub\">").append(lista.size())
                .append(" concursos com o conteúdo organizado matéria a matéria, tópico a tópico, ")
                .append("para estudar com cronograma e revisões programadas.</p>");
        corpo.append("<p>O edital verticalizado transforma o conteúdo programático do concurso numa lista de "
                + "tópicos ordenada, para que você saiba exatamente o que estudar e acompanhe o que já cobriu. "
                + "Cada página mostra as matérias do cargo, os tópicos de cada uma e quantas questões do banco "
                + "tratam deles, além de um resumo de como a banca costuma cobrar. Escolha seu concurso abaixo; "
                + "para aprofundar uma disciplina, use os <a href=\"/materiais\">materiais de estudo</a> e as "
                + "<a href=\"/materias\">questões por matéria</a>. As datas e situações dos editais mudam: "
                + "confirme sempre no edital oficial.</p><ul class=\"lista\">");
        for (var e : lista) {
            corpo.append("<li><a href=\"/editais/").append(h(e.certame().toLowerCase(Locale.ROOT))).append("\">")
                    .append(h(e.orgao())).append(" — ").append(h(e.cargo())).append("</a><span>")
                    .append(h(SITUACOES.getOrDefault(e.situacao(), e.situacao()))).append(" · ")
                    .append(e.materias()).append(" matérias, ").append(e.topicos()).append(" tópicos")
                    .append(e.banca() == null ? "" : " · banca " + h(e.banca())).append("</span></li>");
        }
        corpo.append("</ul>");
        corpo.append(caixaCta("Monte seu cronograma",
                "Escolha o edital, diga quanto tempo tem por dia e receba o plano com as revisões no tempo certo."));
        String jsonLd = json(mapa(
                "@context", "https://schema.org",
                "@type", "CollectionPage",
                "name", "Editais verticalizados — QB Concurso",
                "url", baseUrl + "/editais"));
        return html("Editais verticalizados de concursos públicos | QB Concurso",
                "Edital verticalizado de " + lista.size() + " concursos (PM, PC, PF, PRF, tribunais, fiscal, saúde): "
                        + "matérias e tópicos para estudar com cronograma.",
                "/editais", jsonLd, corpo.toString());
    }

    @GetMapping(value = "/editais/{certame}", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> edital(@PathVariable String certame, HttpServletRequest req) {
        com.concurso.web.DtosPlanejamento.EditalDetalheView d;
        try {
            d = editais.detalhe(certame, null);
        } catch (RuntimeException e) {
            return naoEncontrada();
        }
        var e = d.edital();
        String caminho = "/editais/" + e.certame().toLowerCase(Locale.ROOT);
        StringBuilder corpo = new StringBuilder();
        corpo.append(migalha(List.of(new String[]{"Início", "/"}, new String[]{"Editais", "/editais"},
                new String[]{e.certame(), caminho})));
        corpo.append("<h1>Edital verticalizado — ").append(h(e.orgao())).append("</h1>");
        corpo.append("<p class=\"sub\">").append(h(e.cargo()))
                .append(e.banca() == null ? "" : " · banca " + h(e.banca()))
                .append(" · ").append(h(SITUACOES.getOrDefault(e.situacao(), e.situacao())))
                .append(". ").append(d.materias().size()).append(" matérias e ").append(d.totalTopicos())
                .append(" tópicos, na ordem de cobrança da banca.</p>");
        corpo.append("<h2>Sobre este concurso</h2>");
        corpo.append("<p>").append(h(textos.edital(e.certame()).orElse(
                "O edital de " + e.orgao() + " para " + e.cargo() + " está organizado aqui por matéria e tópico."))).append("</p>");
        var maiores = d.materias().stream()
                .sorted(java.util.Comparator.comparingInt((com.concurso.web.DtosPlanejamento.MateriaView mv) -> mv.totalTopicos()).reversed())
                .limit(3).toList();
        if (!maiores.isEmpty()) {
            corpo.append("<p>São ").append(d.materias().size()).append(" matérias e ").append(d.totalTopicos())
                    .append(" tópicos. As de maior extensão são ");
            for (int i = 0; i < maiores.size(); i++) {
                corpo.append(i > 0 ? (i == maiores.size() - 1 ? " e " : ", ") : "")
                        .append(h(maiores.get(i).materia())).append(" (").append(maiores.get(i).totalTopicos())
                        .append(" tópicos)");
            }
            corpo.append(": é onde o estudo costuma exigir mais tempo, então planeje as revisões com antecedência.</p>");
        }
        textos.banca(e.banca()).ifPresent(t -> corpo.append("<h2>Como a banca ").append(h(e.banca()))
                .append(" costuma cobrar</h2><p>").append(h(t)).append("</p>"));
        corpo.append("<p>Os números de questões abaixo são as do banco do QB Concurso, e servem para mostrar o "
                + "que a banca mais repete. As situações e datas do concurso mudam: confirme no edital oficial.</p>");
        // uma contagem so': seo.materia(slug) refaz a do banco inteiro a cada chamada
        java.util.Set<String> comPagina = new java.util.HashSet<>();
        seo.materias().forEach(pagina -> comPagina.add(pagina.slug()));
        int secao = 0;
        for (var m : d.materias()) {
            if (secao++ == 3) {
                corpo.append(Anuncios.Formato.LISTA.marca());
            }
            corpo.append("<h2>");
            String slugMateria = Slug.de(m.materia());
            if (comPagina.contains(slugMateria)) {
                corpo.append("<a href=\"/materias/").append(h(slugMateria)).append("\">").append(h(m.materia())).append("</a>");
            } else {
                corpo.append(h(m.materia()));
            }
            corpo.append("</h2><ul class=\"lista\">");
            for (var t : m.topicos()) {
                corpo.append("<li>").append(h(t.nome())).append("<span>").append(t.questoes())
                        .append(" questões</span></li>");
            }
            corpo.append("</ul>");
        }
        corpo.append(Anuncios.Formato.LATERAL.marca());
        corpo.append(caixaCta("Estude este edital com cronograma",
                "Marque o que já estudou, receba as tarefas do dia e as revisões de 1, 7 e 30 dias."));
        corpo.append("<p><a href=\"/editais\">← Todos os editais</a></p>");
        String jsonLd = json(mapa(
                "@context", "https://schema.org",
                "@type", "WebPage",
                "name", "Edital verticalizado — " + e.orgao(),
                "url", baseUrl + caminho));
        return comAnuncios(req, truncar("Edital verticalizado " + e.certame() + " — " + e.orgao() + " | QB Concurso", 70),
                truncar("Conteúdo do concurso " + e.orgao() + " (" + e.cargo() + ") matéria a matéria: "
                        + d.totalTopicos() + " tópicos com questões comentadas e cronograma.", 155),
                caminho, jsonLd, corpo.toString());
    }

    // ------------------------------------------------------------------ planos e FAQ

    @GetMapping(value = "/planos", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> planos() {
        List<Plano> lista = seo.planos();
        StringBuilder corpo = new StringBuilder();
        corpo.append(migalha(List.of(new String[]{"Início", "/"}, new String[]{"Planos", "/planos"})));
        corpo.append("<h1>Planos e preços</h1>");
        corpo.append("<p class=\"sub\">Comece grátis e assine quando quiser responder sem limite.</p>");
        for (Plano p : lista) {
            corpo.append("<div class=\"caixa\"><h2>").append(h(p.getNome())).append("</h2>");
            corpo.append("<p><strong>").append(preco(p)).append("</strong>");
            if (p.getCiclo() != null && !p.getCiclo().isBlank()) {
                corpo.append(" / ").append(h(p.getCiclo().toLowerCase(Locale.ROOT)));
            }
            corpo.append("</p><p>");
            corpo.append(p.ilimitado()
                    ? descricaoPlano(p)
                    : "Até " + p.getLimiteDiarioQuestoes() + " questões por dia, com comentário, edital verticalizado, "
                    + "cronograma com revisões e modo de revisão. Não pede cartão.");
            corpo.append("</p></div>");
        }
        corpo.append(caixaCta("Criar conta grátis", "Leva menos de um minuto e não pede cartão."));
        corpo.append("<p><a href=\"/faq\">Dúvidas frequentes</a></p>");

        String jsonLd = json(mapa(
                "@context", "https://schema.org",
                "@type", "WebPage",
                "name", "Planos e preços — QB Concurso",
                "url", baseUrl + "/planos"));

        return html("Planos e preços — QB Concurso",
                "Comece grátis com 10 questões por dia. Planos Básico e Plus com questões ilimitadas "
                        + "e tutor de IA no Plus. Pagamento por Pix ou cartão.",
                "/planos", jsonLd, corpo.toString());
    }

    @GetMapping(value = "/faq", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> faq() {
        List<String[]> perguntas = List.of(
                new String[]{"O que é o QB Concurso?",
                        "É uma plataforma de estudo para concursos públicos: edital verticalizado, "
                                + "cronograma com revisões programadas, questões comentadas por banca e "
                                + "assunto, simulados, treino de discursiva, jurisprudência e modo de revisão do que você errou."},
                new String[]{"Quais concursos são atendidos?",
                        "Concursos policiais (PM, PC, PF, PRF, Politec), tribunais e defensoria, "
                                + "fiscais (SEFAZ), saúde, educação e conselhos da Região Norte e federais. "
                                + "A lista completa está em /editais."},
                new String[]{"Como funciona o cronograma?",
                        "Você escolhe o edital, informa quanto tempo tem em cada dia e a sua dificuldade "
                                + "em cada matéria. O QB distribui os tópicos, encaixa as revisões de 1, 7 "
                                + "e 30 dias e reorganiza tudo conforme você avança."},
                new String[]{"O que o plano gratuito inclui?",
                        "A conta gratuita permite responder até 10 questões por dia, com comentário "
                                + "e fundamento, além da prática aberta sem cadastro."},
                new String[]{"O QB Concurso tem área de jurisprudência?",
                        "Sim, para quem tem conta: a aba Jurisprudência abre com uma vitrine de "
                                + "flashcards sorteados (é só clicar para estudar o enunciado completo) "
                                + "e mantém a lista com busca e filtros. Ela reúne os enunciados "
                                + "vigentes que mais caem em concursos (súmulas e súmulas vinculantes e "
                                + "teses de repercussão geral e de recursos repetitivos dos tribunais "
                                + "superiores), coletados das fontes oficiais, separados por ano, com "
                                + "filtro por tribunal, tipo, matéria e ano e link para a fonte oficial de "
                                + "cada enunciado."},
                new String[]{"O QB Concurso tem treino de prova discursiva?",
                        "Sim, para quem tem conta: a aba Discursiva traz temas de redação, questão "
                                + "discursiva e situação-problema, por certame, com limite de linhas, espelho de correção e "
                                + "autoavaliação por critério. O plano gratuito envia 2 textos por semana; "
                                + "os planos pagos não têm limite de envios nos certames contratados, e a "
                                + "correção assistida por IA é do plano Plus."},
                new String[]{"O QB Concurso tem tutor de IA?",
                        "Sim. O tutor responde dúvidas sobre a questão em estudo, com foco na letra "
                                + "da lei. Ele faz parte do plano Plus e fica na área de fixação."},
                new String[]{"Como funciona o pagamento?",
                        "O pagamento é processado pelo PagBank (Pix ou cartão de crédito). O plano é "
                                + "liberado automaticamente após a confirmação do pagamento."});

        StringBuilder corpo = new StringBuilder();
        corpo.append(migalha(List.of(new String[]{"Início", "/"}, new String[]{"Perguntas frequentes", "/faq"})));
        corpo.append("<h1>Perguntas frequentes</h1>");
        for (String[] par : perguntas) {
            corpo.append("<div class=\"caixa\"><h2>").append(h(par[0])).append("</h2><p>")
                    .append(h(par[1])).append("</p></div>");
        }

        List<Map<String, Object>> itens = new ArrayList<>();
        for (String[] par : perguntas) {
            itens.add(mapa("@type", "Question", "name", par[0],
                    "acceptedAnswer", mapa("@type", "Answer", "text", par[1])));
        }
        String jsonLd = json(mapa(
                "@context", "https://schema.org",
                "@type", "FAQPage",
                "mainEntity", itens));

        return html("Perguntas frequentes — QB Concurso",
                "Dúvidas sobre o QB Concurso: concursos atendidos, cronograma, plano gratuito, "
                        + "tutor de IA e pagamento.",
                "/faq", jsonLd, corpo.toString());
    }

    // ------------------------------------------------------------------ institucional

    private static final String FORNECEDOR = "<p><strong>QB Concurso</strong><br>CNPJ 70.349.443/0001-78<br>"
            + "Rua Raul de Azevedo, 180, Santo Antônio<br>Manaus/AM, CEP 69029-080</p>";

    @GetMapping(value = "/sobre", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> sobre() {
        String oab = textos.juridicoOab().isBlank() ? "" : ", OAB " + h(textos.juridicoOab());
        String corpo = migalha(List.of(new String[]{"Início", "/"}, new String[]{"Sobre", "/sobre"}))
                + """
                <h1>Sobre o QB Concurso</h1>
                <p>O QB Concurso é uma plataforma de estudo para concursos públicos, feita em Manaus. QB vem de
                “Quebrando a Banca”: a ideia é treinar com o tipo de questão que a banca cobra e entender por que
                cada gabarito é o que é. O foco são os concursos do Amazonas e da Região Norte, como Polícia Militar
                e Polícia Civil do Amazonas, e também carreiras federais, como PF e PRF.</p>
                <h2>O que você encontra aqui</h2>
                <ul>
                <li><a href="/editais">Editais verticalizados</a>, com o conteúdo matéria a matéria;</li>
                <li><a href="/materiais">materiais de estudo</a> por disciplina;</li>
                <li>questões por <a href="/materias">matéria</a>, com comentário e fundamento;</li>
                <li>cronograma com revisões programadas, simulados, treino de prova discursiva e jurisprudência dos
                tribunais superiores, para quem cria conta.</li>
                </ul>
                <h2>Quem responde pelo conteúdo</h2>
                <div class="caixa">
                <p><strong>%1$s</strong><br>%2$s%3$s.</p>
                <p><strong>%4$s</strong><br>%5$s%6$s.</p>
                </div>
                <p>A responsável editorial define o que entra no site e a forma de apresentá-lo; a revisão jurídica
                cuida da conferência das questões, dos comentários e dos materiais que tratam de lei. A empresa
                mantenedora, identificada ao fim da página, responde pelo site perante os usuários.</p>
                <h2>De onde vem o conteúdo</h2>
                <p>As questões de prova vêm de cadernos e gabaritos publicados pelas bancas e aparecem com banca, ano
                e órgão. As questões criadas pela plataforma são sempre marcadas como “Autoral” e trazem o fundamento
                na lei e, quando cabe, na jurisprudência. Os materiais são resumos de apoio: não substituem a lei nem
                o edital, que prevalecem em caso de diferença.</p>
                <h2>Como o conteúdo é produzido e revisado</h2>
                <p>Os comentários das questões, os materiais e os editais verticalizados são redigidos com apoio de
                ferramentas de inteligência artificial e conferidos pela equipe do QB Concurso. A conferência usa o
                texto oficial da norma (artigo, parágrafo e inciso), o gabarito publicado pela banca e, nas contas,
                o cálculo refeito. Quando uma lei ou uma decisão dos tribunais muda e a resposta deixa de valer, a
                questão é corrigida ou tirada do ar. Mesmo assim, pode haver erro: confira a lei e o edital antes
                de prova, e avise-nos pelo botão “Reportar erro”.</p>
                <p>Nenhum texto garante aprovação, e nada aqui é consultoria jurídica.</p>
                <h2>Como tratamos erros</h2>
                <p>Toda questão tem o botão “Reportar erro”. O aviso entra na fila de revisão, e a questão é corrigida
                ou sai do ar. Para os materiais, use a página de <a href="/contato">contato</a>.</p>
                <h2>Como o site se mantém</h2>
                <p>Pelos <a href="/planos">planos pagos</a>. As páginas abertas de conteúdo também podem exibir
                publicidade, sempre identificada e só com a sua autorização. Anunciantes não interferem no conteúdo.</p>
                <h2>Empresa responsável</h2>
                """.formatted(h(textos.editorNome()), h(textos.editorFuncao()),
                        textos.editorFormacao().isBlank() ? "" : ", " + h(textos.editorFormacao()),
                        h(textos.juridicoNome()), h(textos.juridicoFuncao()), oab)
                + FORNECEDOR;
        String jsonLd = json(mapa(
                "@context", "https://schema.org",
                "@type", "AboutPage",
                "name", "Sobre o QB Concurso",
                "url", baseUrl + "/sobre"));
        return html("Sobre o QB Concurso — quem somos e de onde vem o conteúdo",
                "O que é o QB Concurso, de onde vêm as questões e os materiais, como os erros são corrigidos "
                        + "e quem é o responsável pelo site.",
                "/sobre", jsonLd, corpo);
    }

    @GetMapping(value = "/contato", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> contato() {
        String corpo = migalha(List.of(new String[]{"Início", "/"}, new String[]{"Contato", "/contato"}))
                + """
                <h1>Contato</h1>
                <p class="sub">Dúvidas, correções de conteúdo, pagamento ou seus dados pessoais.</p>
                <div class="caixa"><h2>E-mail</h2>
                <p><a href="mailto:%1$s">%1$s</a></p></div>
                <div class="caixa"><h2>Formulário</h2>
                <p>Na <a href="/">página inicial</a>, toque no botão “Ajuda” e escolha “Falar com o suporte”.
                Não é preciso ter conta.</p></div>
                <h2>O que informar</h2>
                <ul>
                <li><strong>Erro em questão ou material:</strong> a matéria e o trecho do enunciado, ou o endereço da página.</li>
                <li><strong>Pagamento, cancelamento ou reembolso:</strong> o e-mail da sua conta. Nunca envie o número do cartão.</li>
                <li><strong>Dados pessoais (LGPD):</strong> o que você quer acessar, corrigir ou excluir. Os detalhes
                estão na <a href="/privacidade.html">Política de Privacidade</a>.</li>
                <li><strong>Direitos autorais:</strong> o endereço da página e a identificação da obra.</li>
                </ul>
                <h2>Endereço</h2>
                """.formatted(textos.contatoEmail()) + FORNECEDOR;
        String jsonLd = json(mapa(
                "@context", "https://schema.org",
                "@type", "ContactPage",
                "name", "Contato — QB Concurso",
                "url", baseUrl + "/contato"));
        return html("Contato — QB Concurso",
                "Fale com o QB Concurso: e-mail, formulário de suporte, pedidos sobre dados pessoais e endereço.",
                "/contato", jsonLd, corpo);
    }

    // ------------------------------------------------------------------ robots / ads.txt / sitemap

    @GetMapping("/ads.txt")
    public ResponseEntity<String> adsTxt() {
        return ResponseEntity.ok()
                .contentType(TEXTO)
                .header("Cache-Control", "public, max-age=3600")
                .body(anuncios.adsTxt());
    }

    @GetMapping("/robots.txt")
    public ResponseEntity<String> robots() {
        String corpo = """
                User-agent: *
                Allow: /
                Disallow: /api/
                Disallow: /admin

                # /assets/ fica liberado de proposito: o Googlebot precisa de CSS/JS
                # para renderizar a landing (SPA). Bloquear os assets piora a indexacao.
                Sitemap: %s/sitemap.xml
                """.formatted(baseUrl);
        return ResponseEntity.ok()
                .contentType(TEXTO)
                .header("Cache-Control", "public, max-age=3600")
                .body(corpo);
    }

    @GetMapping("/sitemap.xml")
    public ResponseEntity<String> sitemap() {
        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n");
        url(xml, baseUrl + "/", null);
        url(xml, baseUrl + "/materiais", null);
        url(xml, baseUrl + "/materias", null);
        url(xml, baseUrl + "/planos", null);
        url(xml, baseUrl + "/faq", null);
        url(xml, baseUrl + "/editais", null);
        url(xml, baseUrl + "/sobre", null);
        url(xml, baseUrl + "/contato", null);
        url(xml, baseUrl + "/termos.html", null);
        url(xml, baseUrl + "/privacidade.html", null);
        for (var e : editais.listar(new com.concurso.service.planejamento.EditalService.Filtro(null, null, null, null, null))) {
            url(xml, baseUrl + "/editais/" + e.certame().toLowerCase(Locale.ROOT), null);
        }
        for (MateriaisUnificados.Pagina p : unificados.todas()) {
            url(xml, baseUrl + "/materiais/" + p.slug(), p.atualizadoEm().toString());
        }
        for (MaterialEstudo m : proprios()) {
            url(xml, baseUrl + "/materiais/" + m.getSlug(),
                    m.getAtualizadoEm() == null ? null : DIA.format(m.getAtualizadoEm()));
        }
        for (SeoService.Materia m : seo.materias()) {
            url(xml, baseUrl + "/materias/" + m.slug(), null);
        }
        xml.append("</urlset>\n");
        return ResponseEntity.ok()
                .contentType(XML)
                .header("Cache-Control", "public, max-age=3600")
                .body(xml.toString());
    }

    // ------------------------------------------------------------------ helpers

    private ResponseEntity<String> html(String titulo, String descricao, String caminho,
                                        String jsonLd, String corpo) {
        String pagina = HtmlPaginas.pagina(baseUrl, titulo, descricao, caminho, jsonLd, corpo,
                anuncios.metaVerificacao(), "");
        return ResponseEntity.ok()
                .contentType(HTML)
                .header("Cache-Control", "public, max-age=600")
                .body(pagina);
    }

    /** Paginas de conteudo, as unicas que podem ter anuncio. Desligado, equivale a {@link #html}. */
    private ResponseEntity<String> comAnuncios(HttpServletRequest req, String titulo, String descricao,
                                               String caminho, String jsonLd, String corpo) {
        Anuncios.Pagina p = anuncios.aplicar(req, corpo);
        if (!anuncios.ativo()) {
            return html(titulo, descricao, caminho, jsonLd, p.corpo());
        }
        // a resposta muda com o login e leva nonce: nao pode ficar em cache compartilhado
        ResponseEntity.BodyBuilder resposta = ResponseEntity.ok()
                .contentType(HTML)
                .header("Cache-Control", "private, no-cache");
        if (p.csp() != null) {
            resposta.header("Content-Security-Policy", p.csp());
        }
        return resposta.body(HtmlPaginas.pagina(baseUrl, titulo, descricao, caminho, jsonLd, p.corpo(),
                anuncios.metaVerificacao() + "\n" + p.cabeca(), p.rodape()));
    }

    /** 301 permanente: o Google troca a URL antiga pela nova no índice. */
    private ResponseEntity<String> redirecionar(String caminho) {
        return ResponseEntity.status(HttpStatus.MOVED_PERMANENTLY)
                .header("Location", baseUrl + caminho)
                .header("Cache-Control", "public, max-age=3600")
                .build();
    }

    private ResponseEntity<String> naoEncontrada() {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .contentType(HTML)
                .header("Cache-Control", "no-store")
                .body(HtmlPaginas.naoEncontrada());
    }

    private String json(Object valor) {
        try {
            return mapper.writeValueAsString(valor);
        } catch (Exception e) {
            return "";
        }
    }

    private static Map<String, Object> mapa(Object... chaveValor) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i + 1 < chaveValor.length; i += 2) {
            m.put(String.valueOf(chaveValor[i]), chaveValor[i + 1]);
        }
        return m;
    }

    private String migalha(List<String[]> itens) {
        StringBuilder sb = new StringBuilder("<nav class=\"migalha\">");
        for (int i = 0; i < itens.size(); i++) {
            if (i > 0) {
                sb.append(" › ");
            }
            if (i == itens.size() - 1) {
                sb.append(h(itens.get(i)[0]));
            } else {
                sb.append("<a href=\"").append(h(itens.get(i)[1])).append("\">")
                        .append(h(itens.get(i)[0])).append("</a>");
            }
        }
        return sb.append("</nav>").toString();
    }

    private static String caixaCta(String titulo, String texto) {
        return "<div class=\"caixa\"><strong>" + h(titulo) + "</strong><p>" + h(texto)
                + "</p><a class=\"cta\" href=\"/\">Criar conta grátis</a></div>";
    }

    private static String descricaoPlano(Plano p) {
        if (Plano.PLUS.equals(p.getCodigo())) {
            return "Para quem presta mais de um concurso: questões ilimitadas com comentário e fundamento, "
                    + "até " + p.getCertamesMaximos() + " certames ao mesmo tempo, material de estudo e simulados "
                    + "de cada um, o tutor de IA para tirar dúvidas sobre a questão em estudo e a correção de "
                    + "discursiva por IA, com cota diária.";
        }
        if (Plano.BASICO.equals(p.getCodigo())) {
            return "Para quem foca um único concurso: questões ilimitadas com comentário e fundamento, "
                    + p.getCertamesMaximos() + " certame com material de estudo e simulados, cronograma e revisões. "
                    + "Não inclui o tutor de IA.";
        }
        return "Questões ilimitadas, com comentário e fundamento.";
    }

    private static String preco(Plano plano) {
        if (plano.getValorCentavos() <= 0) {
            return "Grátis";
        }
        return String.format(Locale.forLanguageTag("pt-BR"), "R$ %.2f",
                plano.getValorCentavos() / 100.0);
    }

    private static void url(StringBuilder xml, String loc, String lastmod) {
        xml.append("  <url><loc>").append(h(loc)).append("</loc>");
        if (lastmod != null && !lastmod.isBlank()) {
            xml.append("<lastmod>").append(lastmod).append("</lastmod>");
        }
        xml.append("</url>\n");
    }

    /** Links internos para materiais do mesmo certame (e, em falta, da mesma categoria). */
    private String relacionados(MaterialEstudo atual) {
        List<MaterialEstudo> todos = proprios();
        LinkedHashMap<String, MaterialEstudo> escolhidos = new LinkedHashMap<>();
        for (MaterialEstudo m : todos) {
            if (escolhidos.size() >= 4) {
                break;
            }
            if (m.getSlug().equals(atual.getSlug())) {
                continue;
            }
            if (atual.getConcurso() != null && atual.getConcurso().equals(m.getConcurso())) {
                escolhidos.putIfAbsent(m.getSlug(), m);
            }
        }
        for (MaterialEstudo m : todos) {
            if (escolhidos.size() >= 4) {
                break;
            }
            if (m.getSlug().equals(atual.getSlug()) || escolhidos.containsKey(m.getSlug())) {
                continue;
            }
            if (atual.getCategoria() != null && atual.getCategoria().equals(m.getCategoria())) {
                escolhidos.putIfAbsent(m.getSlug(), m);
            }
        }
        if (escolhidos.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("<h2>Materiais relacionados</h2><ul class=\"relacionados\">");
        for (MaterialEstudo r : escolhidos.values()) {
            sb.append("<li><a href=\"/materiais/").append(h(r.getSlug())).append("\">")
                    .append(h(r.getTitulo())).append("</a></li>");
        }
        sb.append("</ul>");
        return sb.toString();
    }
}
