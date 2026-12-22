package com.concurso.web;

import com.concurso.domain.Question;
import com.concurso.repo.QuestionRepository;
import com.concurso.service.AuthException;
import com.concurso.service.RateLimiter;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Prática gratuita <b>sem conta</b>.
 *
 * <p>Regra de produto: o visitante escolhe <b>uma matéria</b> e responde <b>até 10 questões</b>.
 * O limite é imposto aqui, no servidor — não no frontend. A listagem não devolve gabarito nem
 * comentário; isso só sai na resposta, uma questão por vez.</p>
 */
@RestController
@RequestMapping("/api/publico")
public class PublicoController {

    /** Teto de questões da prática gratuita. */
    static final int LIMITE_QUESTOES = 10;

    /** Janela do limite diário da prática gratuita (o teto de 10 vale por dia, não por minuto). */
    private static final long JANELA_DIARIA_MS = java.time.Duration.ofDays(1).toMillis();

    private final QuestionRepository questoes;
    private final RateLimiter limiter;
    private final com.concurso.service.DiagnosticoService diagnostico;
    private final com.concurso.service.QuestaoService catalogo;
    private final com.concurso.repo.MaterialEstudoRepository materiais;

    public PublicoController(QuestionRepository questoes, RateLimiter limiter,
                             com.concurso.service.DiagnosticoService diagnostico,
                             com.concurso.service.QuestaoService catalogo,
                             com.concurso.repo.MaterialEstudoRepository materiais) {
        this.catalogo = catalogo;
        this.materiais = materiais;
        this.questoes = questoes;
        this.limiter = limiter;
        this.diagnostico = diagnostico;
    }

    /**
     * Status de prontidao da aplicacao (publico, sem segredo).
     *
     * <p>Serve para o deploy e para o suporte: mostra em um GET se banco, e-mail, pagamento e
     * webhook estao realmente configurados, e qual incoerencia existe se houver.</p>
     */
    @GetMapping("/status")
    public java.util.Map<String, Object> status() {
        return diagnostico.resumoJson();
    }

    /**
     * Números reais do banco para a landing (nada de valor fixo no frontend): total, quantas são
     * de prova oficial, quantas já têm comentário, assuntos e certames.
     */
    @GetMapping("/resumo")
    public Map<String, Object> resumo() {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("questoes", questoes.countByAtivaTrue());
        r.put("provasOficiais", questoes.countByAtivaTrueAndOrigem(com.concurso.domain.Origem.PROVA));
        r.put("comentadas", questoes.countComentadasAtivas());
        r.put("assuntos", questoes.countAssuntosAtivos());
        r.put("certames", certames().size());
        return r;
    }

    /** "Guia de estudo — PC-PA (banca CEBRASPE)" -> "CEBRASPE". */
    private static final java.util.regex.Pattern BANCA_NO_GUIA =
            java.util.regex.Pattern.compile("\\((?:banca|refer[eê]ncia)\\s+([^),]+)[^)]*\\)", java.util.regex.Pattern.CASE_INSENSITIVE);

    /**
     * Certames prontos (os mesmos do catálogo de venda), com total de questões, de materiais e a
     * banca declarada no guia de estudo. Alimenta a landing; nada de lista fixa no frontend.
     */
    @GetMapping("/certames")
    @Transactional(readOnly = true)
    public List<Map<String, Object>> certames() {
        Map<String, Long> porMaterial = new java.util.HashMap<>();
        Map<String, String> banca = new java.util.HashMap<>();
        for (com.concurso.domain.MaterialEstudo m : materiais.findAllByOrderByConcursoAscOrdemAsc()) {
            porMaterial.merge(m.getConcurso(), 1L, Long::sum);
            java.util.regex.Matcher b = BANCA_NO_GUIA.matcher(m.getTitulo() == null ? "" : m.getTitulo());
            if (m.getTitulo() != null && m.getTitulo().startsWith("Guia de estudo") && b.find()) {
                String nome = b.group(1).strip();
                banca.putIfAbsent(m.getConcurso(), nome.toLowerCase(java.util.Locale.ROOT).matches("a (definir|confirmar)") ? null : nome.toUpperCase(java.util.Locale.ROOT)
                        .replace("INSTITUTO AOCP", "AOCP"));
            }
        }
        List<Map<String, Object>> lista = new ArrayList<>();
        for (Dtos.ConcursoView c : catalogo.concursos(null, true)) {
            if ("TODOS".equals(c.id())) {
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", c.id());
            item.put("questoes", c.total());
            item.put("materiais", porMaterial.getOrDefault(c.id(), 0L));
            item.put("banca", banca.get(c.id()));
            lista.add(item);
        }
        lista.sort((a, b) -> Long.compare((Long) b.get("questoes"), (Long) a.get("questoes")));
        return lista;
    }

    /** Matérias disponíveis para a prática gratuita, com a quantidade de questões. */
    @GetMapping("/materias")
    public List<Map<String, Object>> materias() {
        Map<String, Long> total = new LinkedHashMap<>();
        for (QuestionRepository.TopicCount t : questoes.findTopicCounts(null, null)) {
            total.merge(t.getMateria(), t.getTotal(), Long::sum);
        }
        List<Map<String, Object>> lista = new ArrayList<>();
        total.forEach((materia, qtd) -> lista.add(Map.of("materia", materia, "questoes", qtd)));
        lista.sort((a, b) -> Long.compare((Long) b.get("questoes"), (Long) a.get("questoes")));
        return lista;
    }

    /**
     * Questões da prática gratuita de UMA matéria. Sem gabarito e sem comentário.
     */
    @GetMapping("/questoes")
    @Transactional(readOnly = true)
    public List<Map<String, Object>> questoes(
            @RequestParam String materia,
            @RequestParam(defaultValue = "10") int quantidade,
            jakarta.servlet.http.HttpServletRequest requisicao) {
        limiter.exigir("publico-questoes:" + ClienteIp.de(requisicao), 40);
        if (materia == null || materia.isBlank()) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Escolha uma materia para praticar.");
        }
        if (quantidade < 1) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Informe ao menos uma questao.");
        }
        if (quantidade > LIMITE_QUESTOES) {
            throw new AuthException(HttpStatus.BAD_REQUEST,
                    "A pratica gratuita libera ate " + LIMITE_QUESTOES + " questoes.");
        }
        List<Question> encontradas = questoes.findByMateriaOrderByIdAsc(materia);
        List<Map<String, Object>> saida = new ArrayList<>();
        for (Question q : encontradas.subList(0, Math.min(quantidade, encontradas.size()))) {
            // copia dentro da transacao: a serializacao acontece depois, sem sessao
            List<String> alternativas = new ArrayList<>(q.getAlternativas());
            saida.add(Map.of(
                    "id", q.getId(),
                    "materia", q.getMateria(),
                    "assunto", q.getAssunto(),
                    "enunciado", q.getEnunciado(),
                    "alternativas", alternativas,
                    "origem", q.getOrigem().name(),
                    "banca", q.getBanca() == null ? "" : q.getBanca(),
                    "ano", q.getAno() == null ? 0 : q.getAno()));
        }
        return saida;
    }

    /** Corrige uma questão da prática gratuita e mostra o comentário. */
    @PostMapping("/responder")
    @Transactional(readOnly = true)
    public Map<String, Object> responder(@RequestBody RespostaPublica request,
            jakarta.servlet.http.HttpServletRequest requisicao) {
        String ip = ClienteIp.de(requisicao);
        limiter.exigir("publico-responder:" + ip, 20);
        // A pratica gratuita libera 10 questoes POR DIA no servidor — nao por minuto. Sem este
        // teto diario, um script rasparia o gabarito/comentario do banco inteiro em minutos.
        limiter.exigir("publico-responder-diario:" + ip, LIMITE_QUESTOES, JANELA_DIARIA_MS);
        if (request == null || request.questaoId() == null || request.alternativa() == null) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Informe a questao e a alternativa.");
        }
        Question q = questoes.findById(request.questaoId())
                .orElseThrow(() -> new AuthException(HttpStatus.NOT_FOUND, "Questao inexistente."));
        if (!q.isAtiva()) {
            // questao tirada do ar pela revisao: a pratica gratuita nao pode servir o gabarito
            throw new AuthException(HttpStatus.NOT_FOUND, "Questao inexistente.");
        }
        boolean acertou = q.getCorreta() == request.alternativa();
        Map<String, Object> saida = new LinkedHashMap<>();
        saida.put("acertou", acertou);
        saida.put("gabarito", q.getCorreta());
        saida.put("explicacao", q.getExplicacao());
        saida.put("fundamento", q.getFundamento());
        return saida;
    }

    public record RespostaPublica(Long questaoId, Integer alternativa) {
    }
}
